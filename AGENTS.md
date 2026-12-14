# Project conventions

## Scope and simplicity

- This is a prototype. Keep implementations simple and proportionate; avoid unnecessary defensive validation and abstractions.
- Trust application-owned objects and backend payloads rather than adding redundant type checks or recursive schema validation. Keep useful HTTP status checks.
- Choose precise variable names that describe the objects they hold.

## Formatting and comments

- Use tabs for indentation, including JSON configuration files.
- Write line comments as `//comment`: no space after `//`, and lowercase initial text. Preserve capitalization of identifiers and proper names.
- Prefer line comments for ordinary Java explanations rather than Javadoc blocks.
- Write XML comments as `<!-- my comment -->`, with a space inside each delimiter and lowercase initial text.
- Preserve existing formatting, line breaks, blank lines, ordering, and useful comments. Avoid unrelated formatting changes that obscure functional diffs.
- Keep comments and documentation useful and concise; avoid obvious warnings and boilerplate advice.

## Design and configuration

- Separate application configuration, resource ownership, and lifecycle adapters. Keep shared services independent of their hosting container.
- Support environment-based deployment configuration without requiring edits to tracked configuration files. Document precedence and defaults.
- Cancel obsolete asynchronous operations rather than merely ignoring their completed results.
- Resolve API URLs relative to the application so non-root deployments work.
- Use native JavaScript ES modules, not CommonJS or experimental module loaders.
- Keep tests straightforward, using direct imports and native mocks where practical. Avoid elaborate test infrastructure and low-value smoke tests.

## Documentation and development

- Separate Development and Deployment instructions. Give editor setup and tests their own development subsections.
- Keep documentation aligned with the state of each commit; introduce commands alongside the functionality they require.
- Reuse the application's existing server for local development rather than adding an unnecessary frontend server.

## Commits and local state

- Use one commit per topic. Keep unrelated migrations, dependency updates, tests, documentation, and tooling changes logically separated.
- Place runtime settings and their explanatory documentation in the commit that introduces the runtime requirement.
- When asked to amend an existing commit, fold the correction into the owning commit rather than leaving a follow-up fixup commit. Update affected later commits as needed.
- Preserve unrelated IDE edits and other working-tree changes when staging or rewriting history. Do not include them in task commits without being asked.
