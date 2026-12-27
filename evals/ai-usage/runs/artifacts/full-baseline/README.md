# Full-baseline evaluation artifacts (legacy)

These runs predate protocol 2.0. Their scores and reading costs are excluded from the separate evaluation of tasks 17–19.

These files preserve packet manifests, read logs, submitted answers, and score reports. The packet directories were created under the system temporary directory and are copied here so the recorded evidence does not depend on temporary-directory retention.

- `original-*` packets use Skill materials from the fixed source commit recorded in each manifest.
- `candidate-01-08/` and `candidate-09-16/` preserve the first candidate trials. The final gate uses `candidate-final-01-08/` and `candidate-final-09-16/`.
- Candidate packets use working-tree materials recorded by SHA-256 in each manifest.
- The packet logs record SHA-256 and byte counts for files or selected sections. The original selected-section source text was not separately archived, so the logs remain the authoritative selection record and this limitation is stated in `full-baseline.md`.
- Candidate score files are created only after independent scoring. These artifacts do not claim fixture builds, integration tests, or deployment validation.
