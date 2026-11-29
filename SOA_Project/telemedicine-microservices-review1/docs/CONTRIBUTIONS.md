# Team contributions

No individual names or contribution history were provided, so this document does not invent authorship. Fill the table from actual Git history and team records before submission.

| Contributor | Branch/commits | Files/features owned | Review/demo responsibility |
|---|---|---|---|
| Add actual team member | Add actual commit hashes | Add verified work | Add demo responsibility |

Recommended team workflow: short-lived feature branches from the shared integration branch; pull requests with one reviewer; tests/build output in the PR; meaningful commit subjects (`feat(appointments): validate provider slot conflicts`, `test(auth): cover verified registration`); never commit `.env`, SMTP credentials, database passwords, or JWT/internal secrets. Use `git log --oneline --decorate --all` and `git shortlog -sne` to report real contributions.
