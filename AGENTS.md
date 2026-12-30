---
description: Read PROJECT_MEMORY.md at the start of every new conversation in MessGame and keep it updated with user approval.
---

# MessGame Agent Instructions

- At the beginning of each new conversation when working in this project, read [PROJECT_MEMORY.md](PROJECT_MEMORY.md) before making assumptions about architecture, coordinate systems, controls, or key files.
- After each iteration that changes code or assets, launch the game (`.\gradlew.bat lwjgl3:run`) so the user can inspect and test the latest build right away.
- During or after making changes that affect the project's architecture, abstraction layers, key files, controls, assets, build/run steps, or known quirks, check whether `PROJECT_MEMORY.md` should be updated. If it needs updating, prompt the user and ask whether to update `PROJECT_MEMORY.md` with the new information before editing it.
- Keep `PROJECT_MEMORY.md` concise and readable for both humans and AI agents.
