# Design Guidelines

When developing, follow clean code practices and consider the SOLID principles and design patterns where they genuinely add value.

Do not apply them automatically. Whenever you identify an opportunity to apply a SOLID principle or a design pattern, stop and explain:

- **What:** the principle or pattern you recommend.
- **Why:** why it fits this specific situation and what problem it solves.
- **Alternative:** briefly mention if a simpler approach is sufficient.

Wait for my approval before implementing it. Avoid unnecessary abstraction, overengineering, or introducing patterns without a clear benefit.

## Example: Dependency Inversion Principle (DIP)

- **What:** callers depend on an interface, not on a concrete class that talks to an outside service.
- **Why:** the outside service can change without touching the callers. In this project:
  - `EmailService` → `GmailEmailService`: switch email provider by adding a new class.
  - `StorageService` → `S3StorageService`: works for MinIO and Cloudflare R2; another provider means a new class.
  - `RegisterCodeStore` → `CaffeineRegisterCodeStore` and `RateLimiter` → `CaffeineRateLimiter`: data lives in app memory today; when the app runs as two copies, add Redis classes and the callers (`AuthService`, controllers) don't change.
- **Alternative:** if there is one provider that will never change and nothing outside the app is involved, a plain class is enough.
