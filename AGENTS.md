# Development Guidelines

## Git Workflow

- Always check `git status` before starting any task.
- Review existing changes and respect the current branch.
- Preserve existing user changes. Never overwrite unrelated work.
- Follow the repository's existing conventions and structure.
- Work incrementally and commit changes as logical units.
- Review `git diff` before staging and committing.
- Run relevant tests, linting, and build checks before committing.

## Commit Strategy

- Create atomic commits based on individual features, fixes,
  refactors, or other logical changes.
- Each commit must have a single, clear purpose.
- Split unrelated changes into separate commits.
- Do not wait until the entire task is finished to commit
  if it contains multiple independent changes.
- Stage only files relevant to the current commit.
- Never commit secrets, credentials, or temporary files.

## Commit Messages

Follow the Conventional Commits format:

- `feat: add user authentication`
- `fix: resolve session expiration issue`
- `refactor: simplify database queries`
- `docs: update installation instructions`
- `test: add authentication tests`
- `chore: update dependencies`
- `perf: optimize database indexing`
- `style: format source files`
- `build: update build configuration`
- `ci: update deployment workflow`

Keep commit messages concise, descriptive, and written
in the imperative mood.

## Git Identity and Attribution

- Always use the Git identity configured in the host environment.
- Respect the effective Git `user.name` and `user.email`.
- Never modify local or global Git identity settings.
- Never override the commit author or committer identity.
- Never add Claude, Anthropic, or any AI as a co-author.
- Never include AI-related `Co-authored-by` trailers.
- Never include AI attribution or generated-by signatures
  in commit messages.
- If no Git identity is configured, ask the user before proceeding.

## Repository Safety

- Never force-push.
- Never rewrite existing commit history without explicit approval.
- Never discard uncommitted user changes.
- Never amend existing commits without explicit approval.
- Never push to a remote unless explicitly requested.
- Do not create or switch branches unless requested or required
  by the repository's established workflow.

## Task Execution

1. Inspect the repository and current Git state.
2. Identify the required changes.
3. Break the work into logical units.
4. Implement one logical unit at a time.
5. Validate the changes.
6. Review and stage relevant files.
7. Create an atomic commit.
8. Repeat until the task is complete.
9. Summarize the changes, commits, and validation results.

create in the case that the folder doesn exits a /docs folder in the root of the project

there will be any feature documented, the doc inside that folder gonna be ordered by feat
for example docs/login/...here it will be login docs related

the goal of that its that the docs has to always represent the most updated state of the project

this has to be updated continuisly
