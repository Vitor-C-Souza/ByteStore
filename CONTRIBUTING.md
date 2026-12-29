# Development workflow

This repository uses an adapted Git Flow with two permanent branches.

## Permanent branches

- `main`: stable version intended for releases.
- `development`: integration branch for the next version.

## Working branches

Create short-lived branches from `development`:

- `feature/<name>`: new functionality.
- `fix/<name>`: non-urgent bug fixes.
- `hotfix/<name>`: urgent corrections that must be released quickly.

Examples: `feature/product-catalog`, `fix/invalid-price-validation`.

## Pull request flow

1. Update your local `development` branch.
2. Create a working branch from `development`.
3. Make small, focused commits.
4. Open a Pull Request targeting `development`.
5. Wait for CI to pass and review the changes.
6. Merge only when CI is green and the PR has no unresolved critical issue.
7. Delete the working branch after merge.

For a release, open a Pull Request from `development` to `main`. Do not commit directly to either permanent branch.

## Commit convention

Use concise Conventional Commit messages, for example:

- `feat: add product catalog`
- `fix: reject negative stock`
- `test: cover category service`
- `docs: update setup instructions`
- `chore: configure CI`

## Continuous integration

GitHub Actions runs `mvn clean verify` with Java 21 on pushes to permanent and working branches, and on Pull Requests targeting `development` or `main`.

A green CI run is required by this project's process before merging. Repository branch protection should also be configured to require the `Build and tests (Java 21)` check where GitHub plan and repository settings allow it.
