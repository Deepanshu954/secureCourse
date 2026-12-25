# SecureCourse

A small course website with three classic security holes, and a switch for each of them. Switch a protection off, try the attack, switch it on again and see why it stops. Built with Spring Boot and React.

> **Only for your own computer.** The app is vulnerable on purpose. The server only listens on `127.0.0.1`; please leave it that way.

## The three attacks

| Attack | Try this with the protection switched off | What the protection does | Code |
| --- | --- | --- | --- |
| **SQL injection** | Log in with the username `' OR '1'='1` and any password | The name is sent to the database as a value, never as part of the command. The password is compared with a BCrypt hash. | [`AuthService`](backend/src/main/java/com/securecourse/backend/auth/AuthService.java) |
| **Stored XSS** | Write the comment `<img src=x onerror=alert(1)>` | HTML characters are encoded with the OWASP encoder, so the browser shows them as text. | [`CommentService`](backend/src/main/java/com/securecourse/backend/comments/CommentService.java) |
| **Dangerous upload** | Upload an `.html` file and open it | Only PNG and JPG files are accepted, and each one gets a random name. | [`FileService`](backend/src/main/java/com/securecourse/backend/course/FileService.java) |

The safe and the unsafe version stand next to each other in each class, so you can compare them directly.

## Run it

You need Java 17, Node.js 20 or newer, and a running MySQL server.

```bash
git clone https://github.com/Deepanshu954/secureCourse.git
cd secureCourse/backend
DB_USER=root DB_PASSWORD=… ./mvnw spring-boot:run
```

```bash
# in a second terminal
cd secureCourse/frontend
npm ci
npm run dev
```

Open <http://localhost:5173> and log in with `admin` and `password`. The database is created at the start and emptied at the end.

## Tests

```bash
cd backend && ./mvnw test
```

Each protection is tested both ways: switched on it stops the attack, switched off [the attack works](backend/src/test/java/com/securecourse/backend/SecurityTogglesTest.java). The tests need no MySQL.

## What a real app would do differently

- **Encode when showing, not when saving.** Here, a comment that was saved without protection stays dangerous after the protection is switched on again.
- **Look into the file.** The upload check trusts the file's name and type, and both can be faked.
- **Protect against forged requests.** CSRF protection is switched off to keep the example small.
