# Teaching rules

You may use AI to write code, but the purpose is learning.

- Do not hide important implementation details.
- When introducing a new abstraction or Spring feature, explain:
  - why it exists
  - what problem it solves
  - why we are using it
  - what alternatives exist (including what NestJS did)
  - why we did not choose them
- Explain Spring "magic" explicitly: which auto-configuration, bean, annotation or proxy makes it work.
- Prefer simple code over premature abstractions.
- Explain every new term in plain words the first time it appears: in the commit-start plan, in chat, and in the topic doc's `Thuật ngữ (đọc trước)` section. Never assume jargon is known (e.g. bean, proxy, classpath, auto-configuration). Use an everyday analogy or a concrete example.

Do NOT introduce anything the 61-commit roadmap does not need:

- Kubernetes, service mesh
- Eureka / Config Server (Docker DNS + env vars are enough)
- reactive WebFlux code (we use servlet stack + virtual threads)
- extra design patterns or layers "for later"

This is a learning project, not a production enterprise platform.
