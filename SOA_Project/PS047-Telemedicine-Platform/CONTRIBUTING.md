# Team contribution and Git workflow

The repository snapshot has no project commits yet. Use this guide for new work; do not backdate or assign unverified work to a teammate.

## Branches

- Keep `main` releasable.
- Create short-lived branches from the latest `main`: `feature/<short-name>`, `fix/<short-name>`, or `docs/<short-name>`.
- Open a pull request for each change. Have another team member review it, resolve feedback, and merge only after the build and relevant checks pass.
- Delete the branch after merge. Do not commit secrets, `.env`, build output, or generated dependencies.

## Commits

Use focused, imperative commit subjects, for example:

    feat(patient): validate profile updates
    fix(gateway): reject tokens with unknown roles
    docs: describe local Compose setup

Keep each commit to one logical change. Explain non-obvious decisions in the body. Do not amend or rewrite shared history after review begins.

## Review checklist

- Keep service-specific code inside its existing module.
- Add or update DTO validation, authorization, error handling, and persistence behavior with the change.
- Run `mvn -f backend/pom.xml clean verify` for backend changes and report any external database or Docker checks that could not be run.
- Update the README/API docs when an endpoint, configuration variable, or run step changes.
- Never include credentials, patient data, or local `.env` files.

## Contribution log

Record verified work in pull requests and use this table for the hackathon submission. Replace the examples with actual contributors and merged PR/commit references; do not infer authorship from filenames.

| Contributor | Work delivered | PR / commit | Review by |
|---|---|---|---|
| Add verified team member | Describe merged work | Link or hash | Reviewer |
