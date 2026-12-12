# README #

This README would normally document whatever steps are necessary to get your application up and running.

### What is this repository for? ###

* Quick summary
* Version
* [Learn Markdown](https://bitbucket.org/tutorials/markdowndemo)

### How do I get set up? ###

* Summary of set up
* Configuration
* Dependencies
* Database configuration
* How to run tests
* Deployment instructions

### Contribution guidelines ###

* Writing tests
* Code review
* Other guidelines

### Who do I talk to? ###

* Repo owner or admin
* Other community or team contact
## Environment Variables (Wajib)

Salin `.env.example` ke `.env` lalu isi. Variabel dibaca `application.properties` via `${...}`.

| Variabel | Wajib | Keterangan |
|---|---|---|
| `JWT_SECRET` | Ya (prod) | Minimal 32 karakter acak (`openssl rand -base64 48`). Profile `local` punya fallback dev. |
| `DB_URL`, `DB_USERNAME`, `DB_PASSWORD` | Prod | Default: Postgres localhost `bengkel`. |
| `GOOGLE_OAUTH_CLIENT_ID`, `GOOGLE_OAUTH_CLIENT_SECRET` | Jika pakai login Google | Kredensial lama pernah ter-commit — wajib rotasi. |
| `RESEND_API_KEY`, `RESEND_FROM` | Jika kirim email | API key [Resend](https://resend.com/api-keys); domain `RESEND_FROM` wajib terverifikasi. Gmail App Password lama pernah ter-commit — wajib revoke. |
| `APP_FRONTEND_URL` | Prod | Untuk link email reset/verifikasi. |
| `APP_CORS_ALLOWED_ORIGINS` | Prod | Comma-separated origin frontend. |
| `APP_RBAC_ENFORCE` | Prod = `true` | `false` = dry-run (pelanggaran permission hanya di-log). |

Menjalankan lokal:

```bash
export JWT_SECRET=$(openssl rand -base64 48)
./mvnw spring-boot:run
```
