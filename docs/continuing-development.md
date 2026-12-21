# Continue development on another computer

Clone the repository and check out the development branch:

```sh
git clone https://github.com/dizzyvy/Junebug.git Junebug
cd Junebug
git switch codex/phase1-polish
git status --short --branch
```

Read `AGENTS.md` and `ROADMAP.md` before working. The feature access matrix is in `docs/feature-access-audit.md`; the core inventory is in `docs/core-abi-availability.md`. Use a filesystem and Git configuration that preserve symbolic links: bundled cores link to tracked files in `junebug-cores/`. If links were checked out as text, correct the checkout before working on core packaging.

All Android compilation, tests and packaging run on GitHub Actions. Do not run Gradle or Android builds locally. Open **Actions → Android APK** on GitHub and select the development branch for a manual run when authorized. Use **Checkstyle** for cloud lint results. Read the workflow YAML for current behavior.

Local credentials, signing keystores, caches and ignored files are not included in a clone. Obtain any required credentials through your usual secure setup; never commit them. Ordinary development does not require release signing secrets. See `AGENTS.md` for Git authorization and project safeguards.
