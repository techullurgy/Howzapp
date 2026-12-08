# Knowledge Base, Todos, Diagrams and Agent Notes

Decision records `D-DOC-nn`. Documentation is part of the change: a change that makes a document wrong is incomplete.

## D-DOC-01: One knowledge-base file per feature

`knowledge-base/frontend/feature-<name>.md`, starting with a maintenance rule ("update this file in the same change …;
keep `todos/todo-<name>.md` in step; siblings: …"), then:

1. **State**: what is implemented and tested, what is missing (pointer to the todo).
2. **Module map**: table of module → layer → role; DI entry (`xxxFeatureConfiguration`); what outside modules it touches.
3. **Layers**: UI (package table of `presentation-impl`, screen flows, look & motion, scoping), domain (use cases,
   tasks, observers, rules), data (API, local store, mapping, sync, outbox).
4. **API design**: routes, DTOs and websocket events the feature uses.
5. **External dependencies**: libraries and why.
6. **Tests**: where they are and what they cover.

Update it whenever modules, use cases/tasks/observers, DB entities, API routes/DTOs, websocket events, dependencies,
tests or behaviour rules change. A new feature gets a new file with the same structure. The design system has its own
file (`knowledge-base/frontend/design-system.md`: presets, tokens, building blocks, rules).

## D-DOC-02: Todos list open work only

`todos/todo-<feature>.md` lists what is not done; finished items leave the todo and are described in the knowledge base.

## D-DOC-03: Module diagrams are kept current

`diagrams/module-graph.md` (all modules top-down in parent-folder boxes, one arrow per dependency) and
`diagrams/module-dependency-trees.md` (one tree per module with its whole subtree), both Mermaid, built from
`settings.gradle.kts` and the relative-path `dependencies:` of every `build.gradle.kts`.

Whenever a module is added, removed, renamed, moved, enabled/disabled, or a relative-path dependency (including
`exported`) changes, update both in the same change: nodes and arrows (`==>` for `exported`), one colour per module
(arrows coloured like the module they point to, same colours in both files), `linkStyle` indices (they count every link
in order, invisible `~~~` ones included), the module/dependency counts in the text, and the trees file's contents table.
Check that the Mermaid renders.

## D-DOC-04: A `CLAUDE.md` (agent notes) at the repo root

It states: the build tool and commands, the module naming and "adding a module" checklist, the templates, the current
state (which groups are active), pointers to the knowledge base, and the project rules that are easy to get wrong
(backing fields, `TextFieldState`, previews, presentation layout, message events). The notes override general skills.
A starter is in `assets/CLAUDE.md.template`.

## D-DOC-05: Reporting

When finishing work, report what changed, the exact verification commands and their results, and what was not verified
(e.g. iOS not built, app not launched).
