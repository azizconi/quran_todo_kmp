@AGENTS.md

## Disk usage rules for agents and subagents
- Do NOT run full Gradle builds (`./gradlew build`, `assembleDebug`, `:composeApp:allTests`) inside a worktree. Each build leaves ~1.4 GB in `composeApp/build` per worktree. Prefer compiling only the module you changed (e.g. `./gradlew :composeApp:compileDebugKotlinAndroid`) and run it at most once.
- Run at most 3 subagents with `isolation: "worktree"` in parallel; reuse a worktree for follow-up work instead of creating a new one.
- When finished, commit your work (the branch keeps the commits), and delete build output you created: `rm -rf composeApp/build .gradle .kotlin` in your worktree.
- Never leave uncommitted changes in a worktree you are done with.
