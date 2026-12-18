package addon

import (
	"bytes"
	"crypto/sha256"
	"encoding/hex"
	"os"
	"path/filepath"
	"testing"
)

func TestFilesystemCache(t *testing.T) {
	content := []byte("PK\x03\x04 fake lpkg bytes")
	updated := []byte("PK\x03\x04 newer lpkg bytes")

	contentChecksum := checksum(content)
	updatedChecksum := checksum(updated)

	testCases := map[string]struct {
		hasChecksum   string
		saves         []cacheSave
		wantFile      bool
		wantHas       bool
		wantSaveError bool
	}{
		"overwrites an existing file on a second save": {
			hasChecksum: updatedChecksum,
			saves: []cacheSave{
				{checksum: contentChecksum, content: content},
				{checksum: updatedChecksum, content: updated},
			},
			wantFile: true,
			wantHas:  true,
		},
		"rejects a checksum mismatch and writes no file": {
			saves: []cacheSave{
				{checksum: checksum([]byte("wrong")), content: content},
			},
			wantSaveError: true,
		},
		"reports not held when the checksum differs": {
			hasChecksum: checksum([]byte("other")),
			saves: []cacheSave{
				{checksum: contentChecksum, content: content},
			},
			wantFile: true,
		},
		"reports not held when the file is absent": {
			hasChecksum: contentChecksum,
		},
		"saves then reports held for a matching checksum": {
			hasChecksum: contentChecksum,
			saves: []cacheSave{
				{checksum: contentChecksum, content: content},
			},
			wantFile: true,
			wantHas:  true,
		},
	}

	for name, testCase := range testCases {
		t.Run(name, func(t *testing.T) {
			directory := t.TempDir()
			cache := NewFilesystemCache(directory)

			var saveError error

			for _, cacheSave := range testCase.saves {
				saveError = cache.Save(
					cacheSave.checksum, bytes.NewReader(cacheSave.content), 1,
				)
			}

			if testCase.wantSaveError {
				if saveError == nil {
					t.Fatal("Save error = nil, want a checksum mismatch")
				}

				entries, _ := os.ReadDir(directory)

				if len(entries) != 0 {
					t.Errorf(
						"directory entries = %d, want 0 after a rejected save",
						len(entries),
					)
				}

				return
			}

			if saveError != nil {
				t.Fatalf("Unexpected save error: %v", saveError)
			}

			if testCase.wantFile {
				fileInfo, error := os.Stat(filepath.Join(directory, "1.lpkg"))

				if error != nil {
					t.Fatalf("Expected 1.lpkg on disk: %v", error)
				}

				if mode := fileInfo.Mode().Perm(); mode != 0o644 {
					t.Errorf(
						"1.lpkg mode = %#o, want 0644 so the workload can read it",
						mode,
					)
				}

				assertGroupWritable(directory, t)
			}

			has, error := cache.Has(testCase.hasChecksum, 1)

			if error != nil {
				t.Fatalf("Unexpected error: %v", error)
			}

			if has != testCase.wantHas {
				t.Errorf("Has = %v, want %v", has, testCase.wantHas)
			}
		})
	}
}

func TestMakeGroupWritableFixesAnExistingDirectory(t *testing.T) {
	directory := filepath.Join(t.TempDir(), "liferay-dev")

	if error := os.Mkdir(directory, 0o755); error != nil {
		t.Fatalf("Unable to create the directory: %v", error)
	}

	if error := MakeGroupWritable(directory); error != nil {
		t.Fatalf("MakeGroupWritable error = %v, want nil", error)
	}

	assertGroupWritable(directory, t)
}

func TestMakeGroupWritableIgnoresAMissingDirectory(t *testing.T) {
	if error := MakeGroupWritable(
		filepath.Join(t.TempDir(), "liferay-dev"),
	); error != nil {
		t.Errorf("MakeGroupWritable error = %v, want nil", error)
	}
}

func assertGroupWritable(directory string, t *testing.T) {
	t.Helper()

	fileInfo, error := os.Stat(directory)

	if error != nil {
		t.Fatalf("Unexpected error: %v", error)
	}

	wantMode := os.ModeDir | os.ModeSetgid | 0o775

	if mode := fileInfo.Mode(); mode != wantMode {
		t.Errorf(
			"Directory mode = %v, want %v so the workload can write to it",
			mode, wantMode,
		)
	}
}

func checksum(data []byte) string {
	sum := sha256.Sum256(data)

	return hex.EncodeToString(sum[:])
}

type cacheSave struct {
	checksum string
	content  []byte
}
