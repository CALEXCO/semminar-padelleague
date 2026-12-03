# Tasks

## 1. Preconditions

- [x] 1.1 Review the full history for secrets, IDs, personal data and local paths, and report the result; stop if anything is found
- [x] 1.2 The owner makes the repository public; verify it, and set approval for outside contributors' workflow runs and protection of `main`
- [x] 1.3 Create the `production` environment with the owner as reviewer and `main` as the only branch, with the owner's approval

## 2. Continuous integration

- [ ] 2.1 Write `ci.yml` with every check; pin actions to SHA; run it on a pull request and verify it passes
- [ ] 2.2 Verify on temporary pull requests that a failing test and a fake secret make the checks fail, that the secret is not printed, and close them
- [ ] 2.3 Verify that checks have a read-only token and no secrets

## 3. Publishing

- [ ] 3.1 Write the publishing job of `deploy.yml` for images and charts; verify a merge publishes both and that failed checks publish nothing
- [ ] 3.2 The owner makes the packages public; verify anonymous download of images and charts

## 4. Azure access

- [ ] 4.1 Show the bootstrap plan, get approval, apply it and store the identifiers as secrets of the `production` environment
- [ ] 4.2 Write `infra.yml`; verify OIDC sign-in from the environment and rejection outside it
- [ ] 4.3 With approval, create the cluster from `infra.yml`; stop and ask if the identity lacks permissions
- [ ] 4.4 Write the deployment job and adapt the scripts to public images; with approval activate it and verify that a merge deploys that commit and passes the smoke test, and that an unready version is rolled back
- [ ] 4.5 With approval, destroy the cluster from `infra.yml`; verify a deployment without a cluster fails clearly and changes nothing
- [ ] 4.6 Comment the deployment job out and verify that a merge signs in to no Azure account

## 5. Documentation and checks

- [ ] 5.1 Search the logs of every workflow for identifiers and secrets
- [ ] 5.2 Document workflows, settings, activation and the deviation in README and `CLAUDE.md`
- [ ] 5.3 Run gitleaks over the files and history
