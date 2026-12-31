# 703: Log and Exception Message Form

The one thing to avoid in a log or exception message is a single complete sentence that ends with a period. This covers the messages that code such as Java, JavaScript, and Go logs or throws. Shell output has its own form, described below. The trailing period on a lone sentence is the problem, not the wording.

These are all correct and must not be flagged:

- A phrase or a single clause with no ending period, such as `PageSpeed scan completed`, `Scan is missing a domain`, or `Unable to start the scan`. A missing period here is correct, never a violation.
- A title, such as `Quota Exceeded`.
- Two or more sentences, each ending with a period, such as `Quota exceeded. Try again later.`

Only a lone `This is a sentence.` needs fixing: drop the period to make it a phrase, or add a second sentence.

## Shell Output

In a shell script, and in a shell command inside a YAML file, end every message with a period, even a lone sentence and even one that starts with `Unable to`: `Unable to download the product version list.` or `Building Docker image.` End a message with a colon instead when it introduces a list or other text that follows. Usage text, a label with a value such as `Product Version: ${version}`, a bare value, and output that another program or a document matches on exactly keep their own form.

**Rationale:** A line with no trailing period reads as a label, and two or more sentences read as a paragraph. The single sentence with one trailing period is the awkward middle, so it is the only form to avoid. Shell output differs because most shell scripts in this repository and in liferay-docker already end their messages with a period.

Per rule 001, if a class's existing messages already follow a different form, match the class rather than this rule.

Outside shell output, a violation is exactly one thing: a single complete sentence that ends with a period. A message without a trailing period is never a violation there, even if it reads as a full sentence. In shell output, a violation is the reverse: a message that reads as a sentence and has no closing punctuation.