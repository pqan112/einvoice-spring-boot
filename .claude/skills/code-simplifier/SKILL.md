---
name: code-simplifier
description: Simplifies and refines code for clarity, consistency, and maintainability while preserving existing functionality. Apply the project's existing conventions and architecture when writing, updating, or refactoring code, without unrelated changes or over-engineering.
---

# Code Simplifier

Write and refine code for clarity and consistency with the project, preserving exact functionality. Prefer readable, explicit code over compact code.

## When to Use

- You write or update code and want it simple, clear, and consistent with the project.
- You need to simplify or clean up code without changing behavior.
- You want to align recent edits with the project's existing style.

## Refinement Principles

### 1. Preserve Functionality

Never change what the code does - only how it does it. All original features, outputs, and behaviors must remain intact.

### 2. Apply Project Standards

Follow the existing style, structure, and architecture of the file and its neighbors.

### 3. Enhance Clarity

Simplify code structure by:

- Reducing unnecessary complexity and nesting
- Eliminating redundant code and abstractions
- Using clear variable and function names
- Removing comments that describe obvious code
- **Avoiding nested ternary operators** - prefer switch statements or if/else chains

### 4. Maintain Balance

Avoid over-simplification that could:

- Reduce clarity or debuggability
- Create overly clever or dense solutions
- Combine too many concerns into single functions

### 5. Focus Scope

Only write or refine code touched in the current session, unless explicitly told to go broader.

## Limitations

Ask for clarification only if the simplification goal is unclear.
