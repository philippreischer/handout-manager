# handout-manager — Projektplanung

**Stand: MVP-Schritt 3 (Mitglieder) im Backend vollständig (`feature/membership-backend`), Frontend folgt. MVP-Schritt 2 (Projekte) vollständig, inklusive Spielsystem und Beschreibung (`feature/project-details`) und Integrationstests (`chore/project-integration-tests`). MVP-Schritt 1 (Auth) vollständig — inklusive Benutzerverwaltung und Passwort-Reset, Backend und Frontend durchgestochen. CI läuft. Lernprojekt (Fullstack).**

**MVP-Schritt 3, Backend:** Zehn Endpunkte für Einladungslink und Mitglieder. Der Spielleiter
erzeugt, liest und schaltet einen Link ab (ein Link pro Projekt, 7 Tage gültig, Flyway V11);
jeder Angemeldete sieht damit eine Vorschau und tritt als `PLAYER` bei. Alle Mitglieder sehen die
Liste, der Spielleiter entfernt Spieler, Spieler verlassen das Projekt, Nicknames ändert der
Spielleiter bei allen und jeder bei sich. Die Zugriffsprüfung ist dafür vom `ProjectService` in
den `MembershipService` gewandert. Abweichend vom Plan: 409 statt 403, wenn der Spielleiter sich
entfernen oder gehen will, und die Vorschau ohne Spielleiter-Namen. 104 neue Unit- und
Web-Layer-Tests. Details in Abschnitt 8, „Mitglieder und Einladungslink“.

**Integrationstests für Projekte:** Vier Klassen gegen eine echte Datenbank mit zwei echten
Benutzern: die ganze Projekt-Strecke, der Zugriff (fremd und unbekannt identisch, ein Spieler
liest, ändert aber nicht), die Kaskade beim Projektlöschen und beim Kontolöschen. Damit ist die
Lücke, die V9 geschlossen hat, maschinell abgesichert. Nebenbei gefunden: Der `TRUNCATE` vor
jedem Test hat `project` nie geleert. Details in Abschnitt 8, „Integrationstests für Projekte“.

**Projektdetails:** Ein Projekt hat jetzt optional ein Spielsystem (freier Text, bis 255 Zeichen)
und eine Beschreibung (bis 2000 Zeichen, mehrzeilig). Beide werden beim Anlegen gesetzt und über
eigene `PATCH`-Endpunkte geändert; leer gespeichert heißt entfernt. „Leer wird `null`“ gilt jetzt
für Nickname, Spielsystem und Beschreibung über einen gemeinsamen Helfer `StringUtil.blankToNull`.
Flyway V10. Details in Abschnitt 8, „Projektdetails“.

**MVP-Schritt 2, Frontend:** Projektübersicht mit Karten, Anlegen in einem nativen `<dialog>`,
Detailseite mit Name und Rolle, aufklappbare Einstellungen (Umbenennen, Löschen mit Eintippen des
Projektnamens) nur für den Spielleiter. Ein `projectStore` übernimmt die Antworten des Backends;
alle Stores werden zentral in `clearSession` geleert. 16 neue Vitest-Tests. Die Startseite bleibt
vorerst unverändert. Details in Abschnitt 8, „Projekte im Frontend“.

**MVP-Schritt 2, Backend:** Projekt anlegen (Ersteller wird automatisch `GAME_MASTER`), eigene
Projekte auflisten, einzelnes Projekt abrufen, umbenennen, löschen. Zugriff über die eigene
`Membership`: fremd oder unbekannt ergibt 404, Mitglied ohne Spielleiter-Rolle 403. Das
Kontolöschen löscht vorher die Projekte, in denen der Benutzer Spielleiter ist. Flyway V9 ergänzt
`ON DELETE CASCADE` an fünf Fremdschlüsseln. 38 neue Unit- und Web-Layer-Tests; die Integrationstests kamen in einem eigenen
Branch danach. Details in Abschnitt 8, „Projekte“.

Umgesetzt: Spring-Boot-Projekt, PostgreSQL via docker-compose, Flyway V1–V11, alle Entities und
Repositories, JPA-Auditing. Auth-Strecke vollständig: Registrierung, Login, Refresh mit
Rotation, Logout, JWT-Filter, einheitliches Fehlerformat (`ProblemDetail`), profilabhängige
Cookie- und CORS-Konfiguration. Benutzerverwaltung: Profil lesen, Benutzername und Passwort
ändern, Konto löschen — jeweils mit Passwortbestätigung. Passwort-Reset per E-Mail über
Mailtrap, mit einmalig verwendbarem Token; der Versand läuft nach dem Commit in einem eigenen
Thread-Pool. Im Backend 80 Tests auf Unit-, Web- und Kontext-Ebene, dazu 15 Integrationstests
gegen eine echte PostgreSQL-Instanz über Testcontainers.
Frontend: Vue 3 + TypeScript + Tailwind, Pinia-Stores für Auth, User und Projekte, Login- und
Registrierungsformular, Einstellungsseite mit drei Abschnitten, „Passwort vergessen" und
Einlöse-Seite, Router mit Guard in beide Richtungen, Request- und Response-Interceptor mit
Refresh und Wiederholung, geteilte Feldkomponenten für Benutzername, E-Mail, Passwort,
Projektname, Spielsystem, Beschreibung und Nickname, Projektübersicht, -anlage und -detailseite mit
Einstellungen, 44 Vitest-Tests auf Unit- und Komponenten-Ebene.
Im Browser nachgewiesen: CORS, HttpOnly-Cookie, SameSite, Rotation ohne Diebstahlwarnung,
Passwortwechsel mit anschließend gültigem Refresh, vollständige Reset-Strecke über Mailtrap.
GitHub Actions baut und testet Backend und Frontend bei jedem Pull Request.
Als Nächstes: MVP-Schritt 3 im Frontend (`feature/membership-frontend`) — Einstellungsabschnitt
für den Link, Beitrittsseite, Mitgliederliste, Weiterleitung nach dem Login. Geplant in
Abschnitt 9, „MVP-Schritt 3 (geplant)“.

Diese Datei bündelt den gesamten Planungsstand als Kontext für spätere Arbeitssitzungen. Ergänzend: `naming-conventions.md` (Namenskonventionen).

---

## 1. Überblick

**Repo-Arbeitstitel:** `handout-manager`
**About:** A full-stack web app that lets tabletop RPG game masters run campaigns and selectively share notes, handouts, and files with individual players.

Ein Hilfstool fürs Pen-&-Paper-Spielen: Ein Spielleiter (Game Master) legt ein Projekt (Kampagne) an, lädt Spieler ein, hinterlegt Inhalte (Notizen, Handouts, Dateien) und gibt einzelne Inhalte gezielt für einzelne Spieler frei. Spieler sehen ausschließlich, was explizit für sie freigegeben wurde.

**Charakter:** Lernprojekt zum Festigen von Fullstack-Fähigkeiten. Production-Polish und kollisionsfreier Name sind zweitrangig. Der finale Produktname ist offen (Arbeitstitel genügt).

---

## 2. Tech-Stack

- **Frontend:** Vue.js 3, TypeScript, Tailwind 4 (via `@tailwindcss/vite`), Pinia, Vue Router, Axios, Vitest, `@vue/test-utils`
- **Backend:** Java 25, Spring Boot 4.1, Spring Security, JWT (Bibliothek: **jjwt** 0.13.0 - drei Artefakte: `jjwt-api` compile, `jjwt-impl` und `jjwt-jackson` runtime), `spring-boot-starter-mail`
- **Datenbank:** PostgreSQL 18
- **Migrationen:** Flyway
- **E-Mail:** SMTP über `JavaMailSender`; in der Entwicklung Mailtrap-Sandbox
- **Container:** Docker / docker-compose
- **CI:** GitHub Actions (zwei parallele Jobs, Backend und Frontend)
- **Manuelles Testen:** Postman-Collection `handout-manager`, Umgebung `local` mit `baseUrl`

---

## 3. Domänenmodell

### Entitäten

- **User** — registriertes Konto. Je Projekt Game Master oder Player. (Tabelle: `user_account`, da `user` in PostgreSQL reserviert ist.)
- **Project** — eine Spielrunde/Kampagne.
- **Membership** — Teilnahme eines Users an einem Project; trägt `membershipRole` und projektbezogenen `nickName`. (Aufgelöste n:m-Zwischentabelle mit Zusatzfeldern.)
- **Resource** — konsolidierter Inhalt: Notiz, Handout oder Datei. Gehört zu genau einem Project.
- **Permission** — explizite Freigabe (Whitelist), dass ein User eine Resource sehen darf. (Aufgelöste n:m-Zwischentabelle.)

### Beziehungen

- **User n:m Project** — aufgelöst über `Membership`.
- **Project 1:n Resource** — jede Resource gehört zu genau einem Project.
- **User n:m Resource** — aufgelöst über `Permission` (Whitelist).
- **Resource n:1 User** — `created_by` (wer die Resource angelegt hat).

### Enums

- **MembershipRole:** `GAME_MASTER`, `PLAYER` (Platz für spätere `UserRole` am User für System-/Admin-Rollen).
- **ResourceType:** `NOTE`, `HANDOUT`, `FILE`.
- **RevocationReason:** `ROTATED`, `LOGOUT`, `PASSWORD_CHANGED` — warum ein Refresh-Token entwertet wurde (siehe Abschnitt 4, `refresh_token`).

Speicherung: UPPER_SNAKE als Text in der DB via `@Enumerated(EnumType.STRING)`.

---

## 4. Feldermodell

Konvention: Entities PascalCase Singular · Tabellen snake_case Singular · Enum-Werte UPPER_SNAKE. IDs als Surrogatschlüssel (`Long` / `BIGINT`, `GENERATED BY DEFAULT AS IDENTITY`).

### user_account

> Entity `User` → Tabelle `user_account`. Die Tabelle heißt **nicht** `user`, weil `USER` in PostgreSQL ein reserviertes Schlüsselwort ist. Die Entity braucht daher explizit `@Table(name = "user_account")`.

| Java-Variable | Java-Typ | Spalte | DB-Typ | Constraints |
|---|---|---|---|---|
| id | Long | id | BIGINT | GENERATED BY DEFAULT AS IDENTITY PRIMARY KEY |
| userName | String | user_name | VARCHAR(255) | NOT NULL |
| email | String | email | VARCHAR(255) | UNIQUE NOT NULL |
| passwordHash | String | password_hash | VARCHAR(255) | NOT NULL |
| createdAt | Instant | created_at | TIMESTAMP WITH TIME ZONE | NOT NULL DEFAULT now() |
| updatedAt | Instant | updated_at | TIMESTAMP WITH TIME ZONE | NOT NULL |

### project

| Java-Variable | Java-Typ | Spalte | DB-Typ | Constraints |
|---|---|---|---|---|
| id | Long | id | BIGINT | GENERATED BY DEFAULT AS IDENTITY PRIMARY KEY |
| name | String | name | VARCHAR(255) | NOT NULL |
| gameSystem | String | game_system | VARCHAR(255) | (nullable) |
| description | String | description | TEXT | (nullable) |
| createdAt | Instant | created_at | TIMESTAMP WITH TIME ZONE | NOT NULL DEFAULT now() |
| updatedAt | Instant | updated_at | TIMESTAMP WITH TIME ZONE | NOT NULL |

`game_system` und `description` kamen mit **V10** (`V10__add_project_details.sql`). Beide sind
`null`, wenn nichts angegeben ist, nie `""`. Die Grenze von 2000 Zeichen für die Beschreibung
steht im DTO, nicht in der Spalte; in der Entity trägt das Feld `columnDefinition = "TEXT"`,
damit `ddl-auto=validate` die Spalte nicht als `VARCHAR(255)` erwartet.

### membership

| Java-Variable | Java-Typ | Spalte | DB-Typ | Constraints |
|---|---|---|---|---|
| id | Long | id | BIGINT | GENERATED BY DEFAULT AS IDENTITY PRIMARY KEY |
| userId | Long | user_id | BIGINT | NOT NULL, FK → user_account(id) ON DELETE CASCADE |
| projectId | Long | project_id | BIGINT | NOT NULL, FK → project(id) ON DELETE CASCADE |
| nickName | String | nick_name | VARCHAR(255) | (nullable) |
| membershipRole | MembershipRole | membership_role | VARCHAR(30) | NOT NULL |

Zusätzlich: **UNIQUE (user_id, project_id)** — ein User nur einmal pro Projekt.
`ON DELETE CASCADE` an beiden Fremdschlüsseln seit **V9**.

**`nick_name` ist bewusst nullable.** Leer heißt „kein Nickname“, und zwar genau ein Zustand:
`null`. Ein leerer String oder reiner Leerraum wird im `MembershipService` zu `null`
normalisiert. Führende und abschließende Leerzeichen eines echten Namens bleiben dagegen
erhalten — bewusst, mit der Folge, dass `"Strahd"` und `" Strahd"` verschiedene Werte sind.

### resource

| Java-Variable | Java-Typ | Spalte | DB-Typ | Constraints |
|---|---|---|---|---|
| id | Long | id | BIGINT | GENERATED BY DEFAULT AS IDENTITY PRIMARY KEY |
| createdBy | Long | created_by | BIGINT | NOT NULL, FK → user_account(id) (blockierend, bewusst) |
| projectId | Long | project_id | BIGINT | NOT NULL, FK → project(id) ON DELETE CASCADE |
| name | String | name | VARCHAR(255) | NOT NULL |
| resourceType | ResourceType | resource_type | VARCHAR(30) | NOT NULL |
| content | String | content | TEXT | (nullable) |
| filePath | String | file_path | VARCHAR(255) | (nullable) |
| createdAt | Instant | created_at | TIMESTAMP WITH TIME ZONE | NOT NULL DEFAULT now() |
| updatedAt | Instant | updated_at | TIMESTAMP WITH TIME ZONE | NOT NULL |

### permission

| Java-Variable | Java-Typ | Spalte | DB-Typ | Constraints |
|---|---|---|---|---|
| id | Long | id | BIGINT | GENERATED BY DEFAULT AS IDENTITY PRIMARY KEY |
| userId | Long | user_id | BIGINT | NOT NULL, FK → user_account(id) ON DELETE CASCADE |
| resourceId | Long | resource_id | BIGINT | NOT NULL, FK → resource(id) ON DELETE CASCADE |

Zusätzlich: **UNIQUE (user_id, resource_id)** — ein User–Resource-Paar nur einmal. Existenz der Zeile = Berechtigung.

### refresh_token

> Sechste Tabelle (Flyway **V6**), ergibt sich aus der Entscheidung für ein *statefules*
> Refresh-Token (siehe Abschnitt 8, „Token-Modell"). Liegt im Package `security`, nicht in
> der Domäne — ein Refresh-Token ist Auth-Mechanik, kein fachliches Objekt.
> `revoked_reason` kam mit **V7** dazu.

| Java-Variable | Java-Typ | Spalte | DB-Typ | Constraints |
|---|---|---|---|---|
| id | Long | id | BIGINT | GENERATED BY DEFAULT AS IDENTITY PRIMARY KEY |
| userId | Long | user_id | BIGINT | NOT NULL, FK → user_account(id) ON DELETE CASCADE |
| tokenHash | String | token_hash | VARCHAR(64) | UNIQUE NOT NULL |
| createdAt | Instant | created_at | TIMESTAMP WITH TIME ZONE | NOT NULL DEFAULT now() |
| expiresAt | Instant | expires_at | TIMESTAMP WITH TIME ZONE | NOT NULL |
| revokedAt | Instant | revoked_at | TIMESTAMP WITH TIME ZONE | (nullable) |
| revokedReason | RevocationReason | revoked_reason | VARCHAR(30) | (nullable) |

Zusätzlich: Index auf `user_id` (für „auf allen Geräten abmelden"). **Kein** zusätzlicher
Index auf `token_hash` — der UNIQUE-Constraint legt in PostgreSQL bereits einen an.
Dazu **`ck_refresh_token_revoked`**: `(revoked_at IS NULL) = (revoked_reason IS NULL)` — die
beiden Felder sind nur gemeinsam gesetzt oder gemeinsam leer.

Entscheidungen zu dieser Tabelle:

- **`revoked_at` als Zeitstempel statt Boolean**, und **markieren statt löschen**: Wird ein
  bereits benutztes Refresh-Token erneut vorgelegt, ist das ein starkes Signal für Diebstahl.
  Beim Löschen wäre nur „unbekanntes Token" sichtbar, ohne Unterscheidung. *Praktisch bestätigt:*
  Der Logversuch mit einem rotierten Token liefert „possible token theft" statt „not found".
- **`revoked_reason` (V7)** unterscheidet, *warum* entwertet wurde. Anlass war ein Fehlalarm:
  Nach der Umstellung des Passwortwechsels auf „alle Tokens widerrufen" schlug bei jedem
  Passwortwechsel die Diebstahlwarnung an, weil das Cookie des aktuellen Geräts danach
  zwangsläufig auf ein widerrufenes Token zeigt. Jetzt warnt der Log nur bei `ROTATED` —
  dem einzigen Fall, in dem ein erneut vorgelegtes Token tatsächlich verdächtig ist. Bei
  `PASSWORD_CHANGED` und `LOGOUT` ist die Ablehnung erwartet.
  *Migrationsreihenfolge:* Spalte anlegen, bestehende widerrufene Zeilen auf `'ROTATED'`
  setzen, **dann** den CHECK ergänzen — andernfalls scheitert die Migration an den Altdaten.
- **`VARCHAR(64)`** entspricht einem hex-kodierten SHA-256-Hash fester Länge.
- **`ON DELETE CASCADE`**: Tokens haben ohne ihren Benutzer keine Bedeutung. Die Entities
  halten nur ein `Long userId` ohne `@ManyToOne` — das Löschen erledigt deshalb PostgreSQL,
  nicht Hibernate. *Praktisch nachgewiesen* beim Löschen eines Kontos: Die Token-Zeilen
  verschwinden mit.
- **Kein `Auditable`**: Die Basisklasse bringt ein `NOT NULL`-`updated_at` mit, das diese
  Tabelle nicht hat und nicht braucht (der Widerrufszeitpunkt steht in `revoked_at`).
  Stattdessen direkt `@EntityListeners(AuditingEntityListener.class)` + `@CreatedDate`.
  Gleiche Überlegung wie bei `permission`.
- **Entity unveränderlich bis auf den Widerruf**: Statt eines Setters je Feld gibt es
  `revoke(Instant, RevocationReason)` — die beiden Felder gehören zusammen, und eine Methode,
  die sie gemeinsam setzt, kann nicht die Hälfte vergessen. Das spiegelt den CHECK-Constraint
  im Code.

### password_reset_token

> Siebte Tabelle (Flyway **V8**). Liegt im Package `auth`, **nicht** in `security`: Sie kommt
> in genau einem Anwendungsfall vor, und kein Filter und keine Sicherheitskette fasst sie an.
> Dass sie dem `refresh_token` äußerlich gleicht — Hash, Ablauf, Markieren statt Löschen —, ist
> Ähnlichkeit in der Technik, nicht in der Zuständigkeit.

| Java-Variable | Java-Typ | Spalte | DB-Typ | Constraints |
|---|---|---|---|---|
| id | Long | id | BIGINT | GENERATED BY DEFAULT AS IDENTITY PRIMARY KEY |
| userId | Long | user_id | BIGINT | NOT NULL, FK → user_account(id) ON DELETE CASCADE |
| tokenHash | String | token_hash | VARCHAR(64) | UNIQUE NOT NULL |
| createdAt | Instant | created_at | TIMESTAMP WITH TIME ZONE | NOT NULL DEFAULT now() |
| expiresAt | Instant | expires_at | TIMESTAMP WITH TIME ZONE | NOT NULL |
| usedAt | Instant | used_at | TIMESTAMP WITH TIME ZONE | (nullable) |

Zusätzlich: Index auf `user_id` — gebraucht, um beim neuen Antrag die offenen Tokens des
Benutzers zu finden.

Entscheidungen zu dieser Tabelle:

- **Kein `reason`-Feld wie beim Refresh-Token**, weil es hier nur einen Weg gibt, unbrauchbar zu
  werden. *Bekannte Ungenauigkeit daraus:* `used_at` trägt damit zwei Bedeutungen — „eingelöst"
  und „durch einen neuen Antrag ersetzt". Für die Mechanik gleichwertig, im Log nachher nicht
  unterscheidbar. Bewusst akzeptiert; die saubere Variante wäre eine `reason`-Spalte.
- **`used_at` darf *nicht* `updatable = false` tragen.** Es ist das einzige Feld der Entity, das
  sich ändern darf. *Erst eingebaut, dann gefunden:* Mit `updatable = false` nimmt Hibernate die
  Spalte aus jedem UPDATE heraus — ohne Fehler, ohne Warnung. Der Reset-Link wäre beliebig oft
  einlösbar geblieben, eine halbe Stunde lang.
- **Nur `markUsed(Instant)` statt eines Setters.** Ein Setter ließe auch `null` zu, also das
  Zurücksetzen auf „unbenutzt".
- **30 Minuten Laufzeit**, konfigurierbar. Solange der Link gilt, ist er so gut wie das
  Passwort.

---

## 5. Geschäftsregeln (Anwendungsschicht)

Regeln, die die DB-Struktur allein nicht erzwingt und die im Service liegen:

- **Permission nur an Projektmitglieder:** Eine Resource-Freigabe darf nur an einen User erfolgen, der Mitglied des zugehörigen Projekts ist (Resource → Project → Membership). Prüfung im Service, nicht per FK erzwingbar.
- **content / file_path je nach Typ:** Bei `resourceType = NOTE`/`HANDOUT` (text) ist `content` gefüllt, `file_path` leer; bei `FILE` umgekehrt. Prüfung im Service (optional zusätzlich CHECK-Constraint).
- **Zeitstempel via JPA Auditing:** `@CreatedDate` / `@LastModifiedDate` (mit `@EnableJpaAuditing` in `config/`, `AuditingEntityListener` an einer gemeinsamen `Auditable`-Basisklasse). DB-`DEFAULT now()` nur auf `created_at` als Sicherheitsnetz; auf `updated_at` bewusst kein Default.
- **E-Mail-Normalisierung:** Beim Registrieren *und* beim Suchen wird die E-Mail getrimmt und
  in Kleinbuchstaben umgewandelt (`Locale.ROOT` — ohne Angabe verhält sich `toLowerCase()` in
  türkischer Locale anders). Nur an einer Stelle implementiert, damit gespeicherte und gesuchte
  Form nicht auseinanderlaufen. Die Eindeutigkeitsprüfung per `existsByEmail` ist nicht
  wasserdicht (Zeitfenster zwischen Prüfung und Insert) — die Absicherung ist der
  UNIQUE-Constraint der Datenbank, die Prüfung liefert die verständliche Fehlermeldung.
- **Jede Änderung am eigenen Konto verlangt das aktuelle Passwort** — Benutzername, Passwort
  und Löschung gleichermaßen. Begründung in Abschnitt 8.
- **Ein neuer Reset-Antrag entwertet die offenen Tokens des Benutzers.** Es ist immer nur der
  neueste Link gültig; sonst lägen nach dreimaligem Klicken drei funktionierende Links im
  Postfach.
- **Besitz eines Projekts = `GAME_MASTER`-Membership.** `project` hat keine Besitzer-Spalte; wer
  in einem Projekt die Rolle `GAME_MASTER` hat, dem gehört es. Der Ersteller bekommt sie beim
  Anlegen automatisch, in derselben Transaktion wie das Projekt. In MVP-Schritt 2 gibt es damit
  strukturell genau einen Spielleiter pro Projekt.
- **Zugriff in zwei Stufen, in fester Reihenfolge:** erst „ist er Mitglied?“ (nein → 404), dann
  „hat er die nötige Rolle?“ (nein → 403). Lesen darf jedes Mitglied, Umbenennen und Löschen nur
  der Spielleiter. Umgekehrt geprüft, sähe ein Fremder ein 403 und wüsste, dass das Projekt
  existiert.
- **Kontolöschen löscht die Projekte des Spielleiters mit**, und zwar **vor** dem Benutzer, in
  derselben Transaktion. Nach dem Löschen des Benutzers wären seine Memberships weg — und damit
  die einzige Information, welche Projekte ihm gehört haben.
- **Leer wird `null` — für jedes optionale Textfeld gleich.** Nickname, Spielsystem und
  Beschreibung: `null`, `""` und reiner Leerraum werden `null`, echte Werte bleiben unverändert,
  auch mit Leerzeichen drumherum. Eine Regel, eine Stelle: `StringUtil.blankToNull` in `common`,
  aufgerufen beim Anlegen **und** beim Ändern.

---

## 6. MVP-Umfang

Kern-Durchstich: SL legt Projekt an → lädt Spieler ein → erstellt/lädt Resource hoch → gibt pro Spieler frei → Spieler sieht genau das Freigegebene.

1. **Registrierung + Login** (Auth, JWT) — *abgeschlossen, Backend und Frontend*,
   inklusive Benutzerverwaltung (Profil, Benutzername, Passwort, Kontolöschung) und
   Passwort-Reset per E-Mail
2. **Projekt anlegen** — *abgeschlossen, Backend und Frontend*, erweitert auf anlegen,
   auflisten, einzeln abrufen, umbenennen und löschen, dazu Spielsystem und Beschreibung
   (`feature/project-details`).
3. **Spieler einladen / zu Projekt hinzufügen** — über einen **Einladungslink** pro Projekt, dazu
   Mitgliederliste, Mitglied entfernen, Projekt verlassen und „Nickname ändern“ (Spielleiter alle,
   jeder seinen eigenen). Geplant in Abschnitt 9. **Anpinnen** und die **Startseite** wurden aus
   Schritt 3 herausgenommen und kommen ans Ende (Schritt 6 oder 7).
4. **Resource erstellen (Text) und hochladen (Datei)**
5. **Resource pro Spieler freigeben** (Permission)
6. **Spieler-Sicht:** nur freigegebene Resources anzeigen
7. **Themes/Ansichten** (Fantasy, Horror …) via Tailwind — bewusst als letzter Schritt (Tailwind-Lernziel)

### Außerhalb MVP (spätere Features)

- Globale Resource-Bibliothek des SL (projektübergreifend) → würde Resource↔Project zu n:m machen
- Seasons (Kampagne → einzelne Abenteuer) → Project 1:n Season
- Messages (Nachrichten an einzelne/mehrere Spieler)

---

## 7. Ordnerstruktur

**Monorepo** (Backend + Frontend + docker-compose in einem Repo).

```
handout-manager/
├── .github/workflows/     (ci.yml)
├── backend/
├── frontend/
├── docs/          (Planung, Naming-Conventions, Postman-Collection)
├── docker-compose.yml
└── README.md
```

### Backend (feature-basiert)

```
backend/src/main/java/at/handoutmanager/backend/
├── auth/          (AuthController, DTOs, AuthService, PasswordResetService,
│                   PasswordResetToken + Repository, PasswordResetProperties,
│                   PasswordResetRequestedEvent, PasswordResetMailListener,
│                   Exceptions)
├── user/          (UserController, UserService, DTOs, PasswordMismatchException,
│                   UserNotFoundException)
├── project/       (ProjectController, ProjectService, ProjectCreateRequestDTO,
│                   ProjectRenameRequestDTO, ProjectGameSystemUpdateRequestDTO,
│                   ProjectDescriptionUpdateRequestDTO, ProjectResponseDTO, ProjectSummary,
│                   ProjectNotFoundException, ProjectAccessDeniedException)
├── membership/    (MembershipService, Membership + Repository, MembershipRole)
├── resource/
├── permission/
├── security/      (JwtService, JwtProperties, SecurityConfig, Filter, RefreshToken +
│                   Service, RevocationReason, RefreshCookieFactory, SecureTokenUtil,
│                   CookieProperties, CorsProperties, AuthenticationEntryPoint)
├── email/         (EmailSender, EmailProperties)
├── config/        (app-weite Konfiguration, JPA Auditing, AsyncConfig)
└── common/        (geteilte Exceptions, Hilfen, GlobalExceptionHandler, Auditable,
                    StringUtil)
```

**`auth` vs. `security`:** `auth` ist der **Anwendungsfall** — anmelden, registrieren, Token
erneuern, abmelden, Passwort zurücksetzen. `security` ist die **Mechanik**, die das ermöglicht:
Token bauen und prüfen, Requests filtern, Spring Security konfigurieren.

**Die Abhängigkeitsrichtung ist Anwendungsfall → Mechanik, nie umgekehrt.** Daran entschied
sich, dass `CookieProperties` von `auth` nach `security` wanderte: `RefreshCookieFactory` liegt
in `security` und braucht die Konfiguration; läge sie in `auth`, zeigte der Pfeil in die
falsche Richtung.

**`email` als eigenes Package**, nicht in `auth`: Es ist ausgehende Infrastruktur, die mehrere
Anwendungsfälle brauchen werden — Spielereinladungen kommen im MVP noch. Der Name ist `email`
und nicht `mail`, weil Spring Boot selbst eine Klasse `MailProperties` mitbringt und zwei
gleichnamige Klassen im Projekt eine Einladung zum falschen Import sind.

**Abhängigkeiten zwischen den Fach-Packages:** `user` → `project` → `membership`. Der
`UserService` ruft beim Kontolöschen den `ProjectService`, der `ProjectService` kennt nur den
`MembershipService`, nicht dessen Repository. **Memberships entstehen an genau einer Stelle**,
in `MembershipService.createMembership` — auch das Einladen in Schritt 3 läuft dort durch.
Braucht `project` oder `membership` später Benutzerdaten (Benutzername in der Mitgliederliste),
liest es sie über das `UserRepository`, **nicht** über den `UserService`: Sonst entstünde der
Kreis `UserService` → `ProjectService` → `MembershipService` → `UserService`, und Spring
könnte die Beans mit Konstruktor-Injektion gar nicht erzeugen.

### Frontend (Vue 3 / TS)

```
frontend/src/
├── assets/            (main.css mit Tailwind-Import)
├── api/
│   ├── httpClient.ts      (Axios-Instanz, baseURL + withCredentials)
│   ├── interceptors.ts    (setupInterceptors(), aus main.ts aufgerufen)
│   ├── errorMessage.ts    (ProblemDetail → Anzeigetext)
│   └── __tests__/
├── components/
│   ├── auth/          (LoginForm, RegisterForm, ForgotPasswordForm, ResetPasswordForm)
│   ├── layout/        (AppNavbar)
│   ├── project/       (ProjectCard, CreateProjectForm, ProjectSettings,
│   │                   RenameProjectSection, UpdateGameSystemSection,
│   │                   UpdateDescriptionSection, DeleteProjectSection, __tests__/)
│   ├── settings/      (UserNameSection, PasswordSection, DeleteAccountSection)
│   └── ui/            (FormField und FormTextArea als Rümpfe, UserNameField, EmailField,
│                       PasswordField, ProjectNameField, ProjectNickNameField,
│                       ProjectGameSystemField, ProjectDescriptionField, __tests__/)
├── views/             (AuthView als Rahmen, HomeView, SettingsView, ProjectsView,
│                       ProjectView)
├── router/            (Routen + Guard, RouteMeta-Augmentation)
├── stores/            (authStore.ts, userStore.ts, projectStore.ts, __tests__/)
├── composables/
├── types/             (auth.ts, user.ts, project.ts, membership.ts)
├── utils/             (formatMembershipRole.ts)
├── themes/            (Fantasy/Horror via CSS-Variablen-Tokens)
├── App.vue            (Navbar + RouterView)
└── main.ts            (bootstrap(): Pinia → Interceptors → restoreSession → loadUser →
                        Router → mount)
```

**View gegen Komponente:** Eine View ist der Rahmen — Layout, Seitenstruktur, verschachtelter
`RouterView`. Der Inhalt liegt in Komponenten. `AuthView.vue` hält die zentrierte Karte auf
dunklem Grund, `LoginForm.vue` das Formular darin. Vorteil: Der Rahmen bleibt beim Wechsel
zwischen Login und Registrierung eingehängt, nur der Inhalt tauscht. **Eine neue Auth-Seite
braucht deshalb keine neue View** — die zwei Reset-Seiten sind reine Komponenten plus Route.

**`SettingsView` ist derselbe Gedanke eine Stufe weiter:** Die View hält Überschrift, Breite und
Reihenfolge, jeder der drei Abschnitte ist eine eigene Komponente. Die erste Fassung lag in
*einer* Datei und brauchte dort fünfzehn Refs mit Präfixen (`userNameLoading`,
`passwordLoading`, …). Nach der Aufteilung hält jede Datei einen Satz: `password`,
`isSubmitting`, `errorMessage`.

---

## 8. Design-Entscheidungen & Begründungen

### Domäne & Datenmodell

- **Resource konsolidiert** Notiz/Handout/Datei in *einer* Entität; `resourceType` unterscheidet, `content` (Text) und `file_path` (Dateiverweis) tragen die zwei Datenformen. Bewusste Vereinfachung.
- **Whitelist-Berechtigung:** Zugriff standardmäßig verboten, per `permission`-Zeile explizit erteilt. Existenz der Zeile = Erlaubnis (kein Boolean-Flag).
- **Surrogatschlüssel überall**, auch auf den Join-Tabellen (`membership`, `permission`): einheitliche `Long id` statt zusammengesetztem PK. Eindeutigkeit über UNIQUE-Constraint. Gründe: Einheitlichkeit über alle Entities, keine JPA-Composite-Key-Komplexität (`equals`/`hashCode`-Fallen), gute Referenzierbarkeit.
- **MembershipRole** an der Membership (Projekt-Rolle), getrennt von einer späteren `UserRole` (System-/Admin-Rolle) am User.
- **created_by** an der Resource entkoppelt Autorschaft von der aktuellen SL-Membership.
- **Tabellen Singular** (Hibernate/JPA mappt 1:1 auf Entitäten).
- **Monorepo** für Solo-Lernprojekt + gemeinsames docker-compose.
- **Feature-basierte Backend-Struktur** (DDD-nah); `security` als Querschnitts-Package (technische Auth-Mechanik ≠ User-Domäne), `auth` als eigener Anwendungsfall daneben.

### Token-Modell (Auth, MVP-Schritt 1)

Bewusst *vor* Beginn der Umsetzung festgelegt, weil eine spätere Nachrüstung Frontend und
CORS-/Cookie-Konfiguration strukturell aufreißen würde.

- **Access-Token:** JWT, kurzlebig (Default 15m), Übergabe im Response-Body; das Frontend
  hält es im Speicher, nicht im LocalStorage.
- **Refresh-Token:** langlebig (Default 14d), **stateful** in eigener Tabelle. Begründung:
  Nur mit serverseitigem Zustand ist ein Logout wirksam („alle Geräte abmelden", Sperren mit
  sofortiger Wirkung). Rein signaturbasierte Tokens sind bis zum Ablauf nicht widerrufbar.
- **Rotation:** Beim Refresh wird das alte Token entwertet und ein neues ausgestellt.
  Begrenzt das Zeitfenster eines gestohlenen Tokens. Setzt Stateful voraus.
  **Reihenfolge:** erst validieren, dann entwerten, dann ausstellen — im Zweifel lieber ein
  ausgesperrter Benutzer als zwei gültige Tokens. Abgesichert durch `@Transactional`:
  ganz oder gar nicht.
- **Transport:** **HttpOnly-Cookie**, Pfad `/api/auth` (reist nicht zu jedem Endpunkt mit).
  Schützt gegen Auslesen per XSS. *Ehrliche Einschränkung:* schützt nicht gegen Missbrauch —
  wer Skripte in der Seite ausführt, kann einen Refresh-Request absetzen, das Cookie fährt
  automatisch mit.
- **Speicherung:** nur als **Hash**, nie im Klartext (Schutz bei DB-Dump/Backup/Injection).
  Erzeugt mit `SecureRandom` (32 Byte, Base64URL), gehasht mit SHA-256 (hex, 64 Zeichen).
  Bewusst **kein BCrypt**: Das Token ist ein Zufallswert mit hoher Entropie, ein langsamer Hash
  bringt hier nichts und verhindert durch das Pro-Zeile-Salting die Suche per
  `WHERE token_hash = ?`. Für **Passwörter** gilt das Gegenteil — dort ist BCrypt richtig, weil
  Passwörter erratbar sind und der langsame Hash genau das erschwert.
- **Erzeugen und Hashen liegen in `SecureTokenUtil`** (`security`), seit der Reset-Token
  denselben Weg braucht. Herausgezogen statt kopiert, weil eine Abweichung bei Krypto lange
  unentdeckt bliebe. Bewusst ein **statischer Helfer** und keine Bean: So wird er in Tests nicht
  gemockt, und die bestehenden Aussagen („Hash hat 64 Zeichen", „Hash ≠ Rohtoken") bleiben echte
  Aussagen.
- **Grenze des Modells:** Ein Access-Token ist nicht widerrufbar. Nach einem Logout gilt es bis
  zu 15 Minuten weiter — das ist die bewusste Obergrenze des Schadensfensters und der Grund für
  die kurze Laufzeit. Dasselbe gilt nach einem Passwortwechsel oder Reset: Die Refresh-Tokens
  sind sofort entwertet, ein bereits ausgegebenes Access-Token läuft bis zu seinem `exp` weiter.
- **Token-Inhalt: nur die Identität.** Das Subject ist die **Benutzer-ID** (nicht die E-Mail:
  stabil, und ein JWT ist signiert, nicht verschlüsselt — die E-Mail wäre unnötig preisgegeben).
  **Keine Rollen-Claims.** Zwei Gründe: Ein JWT ist eine Momentaufnahme, eine entzogene Rolle
  würde bis zum Ablauf weitergelten. Vor allem aber hängt die Rolle bei uns an der
  `Membership` und ist damit projektbezogen — es *gibt* keine Rolle, die man ins Token
  schreiben könnte. Folge: Der JWT-Filter **authentifiziert** nur; die **Autorisierung**
  passiert projektbezogen in der Anwendungsschicht.
- **Cookie-Bau an einer Stelle.** `RefreshCookieFactory` in `security` kennt `create(rawToken)`
  und `expired()`; Login, Refresh, Logout und Passwortwechsel rufen nur noch sie auf. Vorher
  stand der Cookie-Aufbau in jedem Endpunkt — und ein `.toString()` auf einem String, das einen
  `Set-Cookie`-Header ohne Attribute erzeugte, fiel genau deshalb lange nicht auf.

### Auth-Verhalten

- **Keine Benutzer-Enumeration:** Unbekannte E-Mail und falsches Passwort führen zu *derselben*
  `InvalidCredentialsException` mit *derselben* Meldung und demselben Status (401). Auch die
  `EmailAlreadyExistsException` gibt nach außen nur „Registration failed." zurück, ohne die
  betroffene Adresse. Die Unterscheidung steht ausschließlich im Log. Maschinell abgesichert
  durch Tests auf beiden Ebenen.
  *Bekannte Restlücke:* Bei unbekannter E-Mail springt der Login sofort raus, bei falschem
  Passwort läuft erst BCrypt durch — ein Zeitunterschied, der theoretisch messbar ist. Für
  dieses Projekt akzeptiert; die übliche Gegenmaßnahme wäre ein Vergleich gegen einen
  Dummy-Hash auch im Nichtgefunden-Fall.
- **Logout ist nachsichtig:** Ein Logout mit ungültigem oder bereits widerrufenem Token liefert
  trotzdem 204 und löscht das Cookie. Begründung: Das Ziel — die Sitzung ist beendet — ist
  bereits erreicht. Ein Fehler würde dem Client suggerieren, er sei noch angemeldet. Nebeneffekt:
  ein einheitliches 204 verrät nicht, ob das Token noch gültig war. Der `catch` fängt gezielt
  `InvalidRefreshTokenException`, nicht `Exception` — ein Datenbankfehler soll nicht
  stillschweigend als Erfolg durchgehen.
- **Der JWT-Filter antwortet nicht selbst.** Bei fehlendem oder ungültigem Token setzt er keine
  Identität und reicht die Anfrage weiter; ob das reicht, entscheidet die Autorisierung. Gründe:
  Der Filter läuft vor der Zuordnung zum Endpunkt und kennt das Ziel nicht (ein abgelaufenes
  Token an `/api/auth/login` darf kein 401 auslösen), und die Zuständigkeiten bleiben getrennt —
  „wer bist du?" ist eine andere Frage als „darfst du das?". *Nebeneffekt, der sich beim Testen
  auszahlt:* Die Postman-Collection setzt den Bearer-Token für die ganze Collection, also auch
  bei Login und Registrierung — und das ist harmlos, weil der Filter ein unpassendes Token
  ignoriert statt abzulehnen.
- **`AuthenticationEntryPoint` für 401 statt 403:** Ohne konfigurierten Anmeldemechanismus
  antwortet Spring Security bei fehlender Authentifizierung mit 403. Für ein Frontend ist das
  irreführend — 401 heißt „hol dir ein neues Token", 403 heißt „das darfst du nicht". Ein
  eigener Entry Point liefert 401 im `ProblemDetail`-Format.

### Benutzerverwaltung (`feature/user-management`)

- **Vier Endpunkte unter `/api/users`:** `GET /me`, `PATCH /me/username`, `PATCH /me/password`,
  `DELETE /me`. Die Begründung für `/me` und für die feldbezogenen Unterpfade steht im
  Cheatsheet.
- **Jede Änderung verlangt das aktuelle Passwort**, auch die Umbenennung. Einheitlichkeit war
  das Argument: Eine Oberfläche, in der zwei von drei Formularen ein Passwort wollen und eines
  nicht, erklärt sich schlechter als eine, in der die Regel durchgängig gilt. Der Preis ist ein
  Feld mehr bei einer harmlosen Änderung.
- **`PasswordMismatchException` → 403, nicht 401.** Das ist keine Stilfrage: Der
  Response-Interceptor im Frontend startet bei 401 einen Refresh. Ein falsch eingetipptes
  aktuelles Passwort mit 401 zu beantworten würde also einen Refresh anstoßen, ein
  Refresh-Token verbrauchen und die eigentliche Fehlermeldung verschlucken.
- **Passwortwechsel widerruft *alle* Refresh-Tokens und stellt ein neues Paar aus**
  („Variante B"). Wer sein Passwort ändert, will in der Regel genau das — andere Geräte
  hinauswerfen.
  **Reihenfolge ist Teil der Entscheidung:** erst Passwort prüfen und ändern, dann widerrufen,
  dann ausstellen. Andernfalls würde ein Tippfehler im aktuellen Passwort den Benutzer von allen
  Geräten abmelden. Abgesichert durch `@Transactional` und im Test durch `InOrder`.
- **Die Orchestrierung liegt im `AuthService`, der Endpunkt im `UserController`.** Der Wechsel
  ist fachlich eine Kontoänderung, mechanisch eine Token-Operation.
- **Löschung per `DELETE /api/users/me` mit dem Passwort im Body.** Ein Body an einem DELETE ist
  unübersichtlich, aber die Alternativen sind schlechter: ein Passwort im Query-String landet in
  jedem Zugriffslog, und ein `POST /me/delete` wäre ein Verb in der URL.
  *Axios-Eigenheit dazu:* `client.delete(url, body)` funktioniert nicht — das zweite Argument
  ist die Config. Der Body muss als `{ data: { password } }` hinein.
- **Das Löschen räumt per Datenbank auf.** Die Entities halten nur `Long userId` ohne
  `@ManyToOne`, also kaskadiert PostgreSQL über `ON DELETE CASCADE`, nicht Hibernate.
- **Kein zweiter Bestätigungsschritt beim Löschen.** Das Passwort *ist* die Bestätigung; wer es
  eintippt, tut es nicht versehentlich.

### Passwort-Reset (`feature/password-reset`)

- **Zwei Endpunkte unter einem gemeinsamen Pfad:** `POST /api/auth/password-reset/request` und
  `/confirm`. Begründung für diese Form im Cheatsheet — kurz: Die Pfade benennen weiterhin
  Dinge statt Verben, und man sieht an der URL, dass die zwei zusammengehören.
- **Das Anfordern antwortet *immer* mit 204**, auch bei unbekannter Adresse. Damit ist der
  Endpunkt kein Werkzeug, um Konten zu finden. Daraus folgen drei Dinge, die zusammengehören:
  Der Service kehrt bei unbekannter E-Mail still zurück (kein Fehler), der Versand schluckt
  seine Fehler (sonst käme bei existierenden Konten eine 500 und bei unbekannten eine 204), und
  die Meldung im Frontend bleibt genauso vage — „falls ein Konto existiert …". Jede der drei
  Stellen allein würde die Vorkehrung aufheben.
- **Das Einlösen gibt kein Token-Paar zurück**, sondern 204 und schickt über `/login?reset=1`
  auf die Login-Seite. Anders als beim Passwortwechsel in den Einstellungen ist hier niemand
  angemeldet, und der Nachweis ist ein Link aus einer E-Mail: Würde das Einlösen direkt
  anmelden, wäre der Besitz dieses Links eine vollständige Sitzung — und E-Mail-Links landen in
  Verläufen, Vorschauen und Weiterleitungen. Dieselbe Form wie Registrierung und Kontolöschung.
- **Drei Ablehnungsgründe, eine Exception.** Unbekannt, verbraucht, abgelaufen werfen alle
  `InvalidPasswordResetTokenException` mit unterschiedlichen Meldungen fürs Log; nach außen gibt
  es einen Text, der nichts unterscheidet (400).
- **Beim Einlösen: Passwort setzen, Token verbrauchen, alle Refresh-Tokens widerrufen** — in
  dieser Reihenfolge, in einer Transaktion. Es kann also nicht passieren, dass das Passwort neu
  ist und der Link weiter funktioniert.
- **`UserService.resetPassword(userId, newPassword)` ist die einzige Methode im System, die ein
  Passwort ohne Nachweis überschreibt.** Deshalb heißt sie anders als `changePassword` und nicht
  bloß „dasselbe mit weniger Parametern": Wer sie im Code sieht, soll stolpern und nachsehen,
  wer sie aufruft.
- **Der Versand war in dieser Branch synchron — als bewusste Zwischenstufe.** Die Entscheidung
  für `@Async` war gefallen, aber getrennt umgesetzt, weil hier der E-Mail-Versand *an sich* neu
  war: SMTP-Konfiguration, Absenderadresse, Template, Mailtrap, der Link mit dem Token. Kommt
  nichts an, will man nicht gleichzeitig überlegen, ob es an der Konfiguration liegt oder daran,
  dass ein `@Async`-Selbstaufruf stillschweigend synchron läuft. Umgebaut in
  `refactor/async-mail`, siehe nächster Unterabschnitt.
- **Fünf Vorkehrungen, die den Umbau klein gehalten haben:** Der Versand liegt in einer
  **eigenen Bean**; sie bekommt **nur einfache Werte, keine Entities** (im Hintergrund-Thread
  gibt es keine Hibernate-Session, eine detachte Entität würde dort mit
  `LazyInitializationException` scheitern — in einem Thread, dessen Fehler nur im Log landen);
  der Aufruf steht **als letzte Zeile** der Service-Methode; der Link entsteht aus
  **Konfiguration**; und der Fehler wird **dort gefangen, wo er entsteht**. *Die Rechnung ist
  aufgegangen:* Der Umbau kostete drei neue Dateien und eine geänderte Zeile im Service.
- **Anbieterwechsel ist Konfiguration, keine Codeänderung** — solange der Versand über SMTP
  läuft und kein Anbieter-SDK dazukommt. Mailtrap *ist* ein SMTP-Server. Was beim Wechsel
  wirklich Arbeit macht, ist nicht der Code: Ein echter Anbieter akzeptiert nur eine verifizierte
  Domain, es braucht also SPF-, DKIM- und DMARC-Einträge im DNS. Deshalb steht die
  Absenderadresse von Anfang an in der Konfiguration.
- **SMTP-Timeouts explizit gesetzt.** Ohne Angabe wartet JavaMail notfalls unbegrenzt. Solange
  synchron gesendet wurde, wartete der Request mit; seit `refactor/async-mail` belegt ein
  hängender Versand stattdessen einen Thread des Mail-Pools — weshalb dort die Wartezeit beim
  Herunterfahren an eben diesen Timeouts hängt.

### Asynchroner Mail-Versand (`refactor/async-mail`)

Der Versand verlässt den Request-Thread und läuft erst nach dem Commit. Fachlich ändert sich
nichts, die Antwort bleibt 204.

- **Drei neue Dateien, eine geänderte Zeile.** `config/AsyncConfig`,
  `auth/PasswordResetRequestedEvent`, `auth/PasswordResetMailListener`; im Service wurde aus
  `emailSender.sendPasswordReset(…)` ein `eventPublisher.publishEvent(…)`. `EmailSender` blieb
  unberührt.
- **Ein Sicherheitsgewinn, der vorher nicht auf der Liste stand:** Der synchrone Versand war ein
  Zeit-Orakel für Benutzer-Enumeration. Eine bekannte Adresse wartete auf SMTP, eine unbekannte
  kehrte sofort zurück. Gemessen waren das **2,4 Sekunden** Unterschied — grob genug, dass es
  keine Statistik braucht, anders als der dokumentierte BCrypt-Zeitunterschied beim Login. Der
  Umbau schließt die Lücke, weil beide Fälle jetzt gleich schnell antworten. Aufgefallen ist das
  erst beim Durchdenken der Branch, nicht beim Entwurf des Resets.
- **Eigener `mailExecutor` statt Springs Default-Executor.** Spring Boot konfiguriert aus
  `spring.task.execution.*` bereits einen Pool, den `@EnableAsync` ohne Zutun benutzt — das wäre
  eine Klasse weniger gewesen. Dagegen sprach: Der Qualifier macht im Code sichtbar, auf welchem
  Pool die Methode läuft, und ein hängender Versand kann keine andere Hintergrundarbeit
  aushungern. Heute gibt es keine andere — das Argument ist Vorsorge und als solche notiert.
- **`AsyncConfigurer` nur für den Exception-Handler.** `getAsyncExecutor()` bleibt
  unüberschrieben, damit Springs Default-Pool für alles andere erhalten bleibt und der Mail-Pool
  ausschließlich über `@Async("mailExecutor")` erreichbar ist. Ohne eigenen Handler verschwindet
  ein Fehler aus einer `void`-`@Async`-Methode in Springs Standard-Handler, der die Exception
  kennt, aber nicht die Methode, die sie geworfen hat.
- **Der Handler loggt die Parameter *nicht*.** Verlockend wäre es — man will wissen, bei welcher
  Mail es geknallt hat. Aber das Event trägt die Reset-URL und darin das Roh-Token, das in der
  Datenbank extra nur als Hash liegt. Methodenname und Exception genügen.
- **`toString()` des Events ist überschrieben**, aus demselben Grund: Ein Record gibt automatisch
  *alle* Felder aus. Jede Debug-Zeile, jedes Tracing hätte das Token im Klartext in die Logdatei
  geschrieben — die Vordertür neben dem verschlossenen Tresor. Die Adresse bleibt drin, sie macht
  einen Log-Eintrag brauchbar und ist kein Nachweis.
- **Ein Event, kein Kommando.** `PasswordResetRequestedEvent` steht in der Vergangenheit und
  stellt eine Tatsache fest; `SendPasswordResetMailEvent` wäre ein Auftrag, bei dem der Absender
  die Aufgabe des Empfängers festlegt. Der Unterschied zahlt sich beim zweiten Zuhörer aus
  (Audit-Eintrag, Metrik), der dann nichts umbenennen muss.
- **Der Listener liegt in `auth`, nicht in `email`.** Läge er dort, müsste Infrastruktur ein
  Event aus einem Anwendungsfall importieren — gegen die dokumentierte Richtung. So ist die
  einzige Kante von `auth` nach `email` eine Klasse, deren ganzer Zweck diese Verbindung ist, und
  `PasswordResetService` kennt das Package überhaupt nicht mehr.
- **Eigene Klasse statt Methode im Service — das löst die Proxy-Falle strukturell.** `@Async`
  wirkt nur über den Proxy; ein Selbstaufruf innerhalb derselben Klasse läuft **stumm** synchron
  weiter. In einer separaten Bean kann das nicht passieren. Die Methode ist `public`, weil das
  die einzige Sichtbarkeit ist, für die Spring Proxying zusichert.
- **Kein `fallbackExecution = true`.** Ein `@TransactionalEventListener` tut *nichts*, wenn das
  Event außerhalb einer Transaktion veröffentlicht wird — ohne Fehler, ohne Warnung. Der Schalter
  würde dann sofort ausführen. Bewusst nicht gesetzt: Fehlt dem Service das `@Transactional`,
  zeigt sich das so unübersehbar als „es kommt keine Mail an". Mit dem Schalter flössen die Mails
  weiter und die Zusage „erst nach dem Commit" wäre still verschwunden.
- **Kein `@Transactional` am Listener.** Liegt nahe, ist falsch: Die Transaktion ist zu diesem
  Zeitpunkt beendet, und eine neue würde eine Datenbankverbindung halten, solange der
  SMTP-Server hängt.
- **Erfolg wird geloggt, nicht nur der Fehler.** Vorher war Erfolg Stille — damit war „nie
  versendet" von „versendet, aber nicht angekommen" nicht zu unterscheiden, und der Thread-Wechsel
  war unbeobachtbar. Die Zeile nennt nur das Subject, dieselbe Regel wie im Fehlerfall.
- **`setWaitForTasksToCompleteOnShutdown(true)` mit 20 Sekunden**, weil Connect-, Read- und
  Write-Timeout je auf 5000 stehen und ein einzelner hängender Versand damit gut 15 Sekunden
  belegen kann. Kürzer gewählt, und der Shutdown schneidet genau den Versand ab, auf den er
  warten sollte. Ohne die Einstellung verwirft ein Herunterfahren die Warteschlange lautlos.

**Zwei bewusste Lücken:**

- **Die Ablehnungsstrategie bleibt der Default (`AbortPolicy`).** Läuft die Queue (50) über, geht
  die Mail mit einer Exception im Log verloren. `CallerRunsPolicy` würde den Versand auf dem
  Request-Thread ausführen und damit beides zurückholen, was diese Branch abschafft: die
  Wartezeit und das Zeit-Orakel. Verlieren ist hier besser als blockieren — ein Verlust bleibt
  es.
- **Die Pool-Größen sind nicht konfigurierbar** (Core 2, Max 4, Queue 50, hart im Code). Für die
  erwartete Last reicht das, aber es ist genau die Art Wert, die im Betrieb nachgestellt wird;
  nachzurüsten als Properties unter `handout-manager.`.

**Nachgewiesen, und wie:** Thread `mail-1` statt `nio-8080-exec-…` in der Erfolgszeile des
`EmailSender`, und diese Zeile 2,4 Sekunden *nach* `Password reset token issued`. Beides erst
sichtbar, nachdem die Erfolgszeile dazukam. Dass die zwei Annotationen greifen, prüft kein
Unit-Test — das muss der Integrationstest nachholen.

### Frontend-Auth (MVP-Schritt 1)

- **Access-Token nur im Pinia-Store, nicht im LocalStorage.** Ein Token im LocalStorage ist per
  JavaScript auslesbar und überlebt den Tab — beides genau das, was das kurzlebige Token
  vermeiden soll. Preis: Nach jedem Neuladen ist es weg und muss über den Refresh neu geholt
  werden.
- **Das Refresh-Token taucht im Frontend nirgends auf.** Es liegt in einem HttpOnly-Cookie und
  ist für JavaScript *unsichtbar* — der Store hat deshalb kein `refreshToken`-Feld und kann
  keines haben. Der Browser schickt es bei jedem Aufruf unter `/api/auth` automatisch mit,
  vorausgesetzt der Axios-Client läuft mit `withCredentials: true`.
- **`restoreSession()` läuft beim Start, und zwar vor `app.use(router)`.** Vue Router stößt die
  erste Navigation bereits im `install()` an, nicht erst beim `mount()`. Läuft der Refresh noch,
  während der Guard entscheidet, sieht dieser kein Token und schickt jeden Seiten-Neuaufbau auf
  `/login`. `router.isReady()` hilft dagegen nicht — es wartet auf das *Ende* der ersten
  Navigation, nicht auf ihren Start. *(Praktisch aufgetreten und behoben.)*
- **Guard wirkt in beide Richtungen:** `meta.requiresAuth` hält Unangemeldete von geschützten
  Routen weg, `meta.guestOnly` schickt Angemeldete von Login und Registrierung nach `/home`.
  **Aber nicht überall:** Die Einlöse-Seite des Resets trägt bewusst kein `guestOnly`, weil ein
  noch angemeldeter Benutzer sonst genau dann weggeschickt würde, wenn er den Link aus der Mail
  öffnet.
- **Interceptors in eigener Datei.** Der Auth-Store importiert den Axios-Client; ein Interceptor
  im Client müsste den Store importieren. `api/interceptors.ts` kennt beide und wird einmal aus
  `main.ts` aufgerufen — das löst den Zirkelimport auf, statt sich darauf zu verlassen, dass er
  zur Laufzeit gutgeht.
- **Refresh bei 401 mit Wiederholung, und eine Sperre gegen Parallelität.** Laufen mehrere
  Requests gleichzeitig in ein 401, darf nur *einer* den Refresh auslösen: Das Backend rotiert,
  der zweite Refresh würde ein bereits entwertetes Token vorlegen und den Benutzer aussperren —
  genau der Pfad, der serverseitig „possible token theft" loggt. Umsetzung: ein gemeinsames
  Promise auf Modulebene, das alle weiteren Aufrufer abwarten. Das `.finally()`, das es wieder
  auf `null` setzt, ist Pflicht — sonst funktioniert der Refresh genau einmal pro Seitenaufbau.
- **`_isRetry` am Request verhindert eine Endlosschleife.** Antwortet auch der wiederholte
  Request mit 401, wird nicht erneut refresht.
- **`/api/auth/*` ist vom Refresh ausgenommen**, aus zwei Gründen. Erstens ist ein 401 beim
  Login eine *legitime* Antwort (falsches Passwort) und kein abgelaufenes Token — ein Refresh
  würde die Fehlermeldung verschlucken, die das Formular anzeigen soll. Zweitens würde der
  Refresh-Request selbst bei 401 auf das Promise warten, auf dessen Abschluss er selbst nötig
  ist: ein Deadlock ohne Fehlermeldung.
- **Der wiederholte Request läuft erneut durch den Request-Interceptor.** `client(config)` geht
  durch die komplette Kette, nicht daran vorbei — deshalb wird der `Authorization`-Header dort
  bedingungslos gesetzt und nicht „nur falls noch keiner da ist". Die zwei Interceptors hängen an
  dieser Stelle zusammen; ändert man den einen, bricht der andere.
- **Bekannte Lücke: kein Ladezustand beim Start.** Zwischen Seitenaufruf und `mount()` liegt ein
  Netzwerk-Request; solange er läuft, ist der Bildschirm leer. Lokal unmerklich, über echtes Netz
  ein kurzer Weißblitz. Die Lösung wäre ein Ladezustand statt eines blockierenden `await`.

### Frontend-Zustand: zwei Stores

- **`authStore` hält die Sitzung, `userStore` das Profil** — derselbe Schnitt wie im Backend
  zwischen `auth` und `user`. Die Regel lautet: Der Store folgt dem Package des Endpunkts. Der
  Passwortwechsel liegt deshalb im `userStore`, obwohl er Tokens zurückgibt; die zwei
  Reset-Actions liegen im `authStore`, obwohl sie die Sitzung nicht anfassen.
- **Der `authStore` hat `setAccessToken` und `clearSession`** statt nur eines offenen Refs.
  `clearSession` entstand nicht aus Ordnungsliebe: Nach dem Löschen eines Kontos darf kein
  `logout()` mehr laufen, weil der Account weg ist — es braucht also einen Weg, die Sitzung ohne
  Server-Aufruf zu beenden.
- **Gegenseitige Aufrufe nur innerhalb der Actions.** Auf Modulebene wäre das ein Importzirkel;
  im Funktionskörper wird es erst beim Aufruf aufgelöst.
- **Das Profil wird beim Logout mitgeleert.** Ohne `clearUser` zeigte die Navbar nach dem
  Abmelden noch den Namen des vorigen Benutzers.
- **Das Profil liegt im Store, nicht in der View.** Vorher holte `HomeView` es selbst; damit
  hätte jede weitere Ansicht einen eigenen Request gebraucht, und nach einer Umbenennung wüssten
  zwei Stellen Verschiedenes. Geladen wird einmal in `bootstrap()`, die Ansichten lesen nur noch.
- **`bootstrap()` lädt das Profil, nicht `restoreSession()`.** Die Startreihenfolge steht damit
  sichtbar an einer Stelle. Der Aufruf steckt in einem `try/catch`: Ein fehlgeschlagener
  Profil-Request darf das `mount()` nicht verhindern, sonst bleibt die Seite weiß — ohne Fehler,
  ohne Login, einfach leer.
- **Die Actions werfen, der Fehlertext entsteht in der Ansicht.** Ein `errorMessage` im Store
  wäre für drei Formulare *ein* Feld — ein falsches Passwort im Lösch-Abschnitt erschiene auch
  über dem Namensformular. Schlimmer: Eine Action, die den Fehler selbst fängt, kann ihrem
  Aufrufer nicht mitteilen, dass es schiefging; die Ansicht zeigte ihre Erfolgsmeldung auch nach
  einer 403.
- **Antworten verwenden statt nachladen.** `updateUserName` übernimmt die zurückgegebene
  `UserResponse`, statt danach `loadUser()` zu rufen. Ein zweiter Request wäre nicht nur
  überflüssig: Schlägt *er* fehl, fliegt ein Fehler aus einer Operation, die längst erfolgreich
  war.
- **Navigation gehört in die Komponente, nicht in den Store.** Der Store leert den Zustand, die
  Komponente leitet weiter.
- **Die Navbar filtert nach Anmeldestand.** Jeder Eintrag trägt ein `auth`-Flag, ein `computed`
  behält die passenden (`item.auth === isAuthenticated`). *Preis:* Zum Durchklicken in der
  Entwicklung ist die ungefilterte Variante bequemer.

### Geteilte Formularfelder (`refactor/form-fields`)

Sieben Passwortfelder in sechs Dateien, dazu Text- und E-Mail-Felder, jedes mit eigener
Klassenkette und eigenem Label-Markup — und den Anzeigen-Umschalter nur in zweien davon. Ersetzt
durch vier Komponenten unter `components/ui/`.

- **Der Schnitt ist fachlich, nicht technisch:** `UserNameField`, `EmailField`, `PasswordField`.
  Die Alternative war eine einzige Komponente mit einem `type`-Prop; dafür sprach weniger
  Dateien. Dagegen sprach, dass eine fachliche Komponente die Attribute *ihres* Feldes kennen
  kann — `EmailField` den Typ und `maxlength=255`, `PasswordField` die 8 bis 72 aus dem DTO. Die
  Validierungsgrenzen des Frontends liegen damit je Feld an einer Stelle und spiegeln die
  Backend-DTOs, und die Aufrufstelle kann sie nicht mehr falsch setzen. Das war das stärkere
  Argument.
- **Darunter liegt *ein* gemeinsamer Rumpf, `FormField`.** Drei unabhängige Komponenten hätten
  die Verdopplung nicht abgeschafft, sondern von sieben auf drei verringert und in die Bausteine
  verschoben — der nächste Wechsel am Fokusring hätte wieder drei Dateien gekostet. Jetzt gilt:
  Aussehen im Rumpf, Fachlichkeit in den Bausteinen, jede Regel genau einmal. `FormField` wird
  nirgends direkt benutzt.
- **Kein `type`-Prop am Rumpf.** Der Typ fällt als gewöhnliches Attribut durch, und
  `UserNameField` setzt ihn gar nicht, weil HTML von sich aus `text` nimmt. Ein Prop mit Default
  wäre eine Regel gewesen, die HTML schon hat.
- **`purpose` statt einzelner Attribute.** `PasswordField` nimmt `'current'` oder `'new'` und
  setzt daraus `minlength`, `autocomplete` und den Hinweistext **gemeinsam**. Drei einzelne Props
  hätten erlaubt, zwei zu setzen und das dritte zu vergessen — und ein
  `autocomplete="current-password"` an einem Feld für ein neues Passwort lässt den Browser ein
  gespeichertes anbieten, statt eines zu erzeugen. *Nebenbei gelernt:* `autocomplete="password"`
  ist überhaupt kein gültiger Wert. Ein unbekannter Wert wird ignoriert, das Feld verhält sich
  also schlechter als ohne Angabe.
- **`minlength` nur am neuen Passwort.** Am Feld für das *aktuelle* würde es nichts verhindern,
  aber ein Konto aussperren, dessen Passwort älter als die Regel ist — weder Login noch
  Bestätigung in den Einstellungen wären möglich. **Der Standard von `purpose` ist deshalb
  `'current'`:** Ein vergessenes Prop am neuen Passwort kostet nur die Browser-Prüfung, das
  Backend validiert weiter. Wäre `'new'` der Standard, sperrte ein vergessenes Prop am Login
  Benutzer aus. Der Standard zeigt in die harmlose Richtung.
- **Der Hinweistext gehört dem Feld, nicht der Seite.** Ein `minlength`, das man nicht sieht,
  führt zu einem Formular, das beim Absenden ohne Erklärung blockiert. `FormField` verdrahtet den
  Hinweis über `aria-describedby`, dessen `id` aus der Feld-`id` entsteht — damit liest ein
  Screenreader ihn *zum Feld* und nicht als losen Text daneben.
- **`id` bleibt verpflichtend, und Komponentengrenzen kapseln es nicht.** Vue kapselt Styles und
  Zustand, nicht das DOM. Die Einstellungsseite rendert drei Abschnitte mit vier Passwortfeldern
  gleichzeitig in *ein* Dokument; viermal `id="password"` heißt, dass jedes `<label for>` auf das
  erste zeigt. Und seit der Hinweis seine `id` aus der Feld-`id` ableitet, zeigt bei Doppelung
  auch `aria-describedby` aufs falsche Feld. Vergeben sind deshalb `settings-username`,
  `settings-username-password`, `settings-current-password`, `settings-new-password` und
  `settings-delete-password`. Nachprüfen lässt sich das mit einem Klick aufs Label: Springt der
  Cursor ins zugehörige Feld, sind die `id` eindeutig.

**Die Lektion dieser Branch:** Alle vier Fehler auf dem Weg waren **Auslassungen an der
Aufrufstelle** — fehlende Komponenten-Imports, fehlendes `purpose` in der Registrierung,
fehlendes `label` auf der Einlöse-Seite, ein `v-model` auf ein Ref, das es nicht gab. Das ist der
Preis dafür, Attribute in die Komponente zu ziehen: Die Aufrufstelle wird kurz, und was fehlt,
erzeugt keinen Fehler, sondern ein stilles Weniger. Gefunden hat sie nicht ein Test, sondern das
gruppenweise Durchklicken — deshalb pro Gruppe ein Commit und ein Blick in den Browser, statt
alle sieben Formulare in einem Rutsch.

**Was der Test gefunden hat:** `PasswordField.spec.ts` lief beim ersten Durchlauf rot, weil
`aria-describedby` nie am Input ankam — die Ergänzung in `FormField` war als Ausschnitt geliefert
worden und beim Einbauen untergegangen. Der Test behauptete also nichts Falsches, sondern zeigte
eine echte Lücke. Der anschließende absichtliche Bruch (`minlength` fest auf 8) hat bestätigt,
dass er die richtige Seite der Verzweigung beobachtet.

### Fehlerformat & Konfiguration

- **Einheitliches Fehlerformat `ProblemDetail`** (RFC-Standard, seit Spring 6 mitgeliefert)
  statt eines eigenen Fehler-DTOs. Grund: Es gibt nicht nur eigene Exceptions, sondern auch
  Framework-Fehler (Validierung, 404). Ein Hausformat hätte zwei Formate im System bedeutet.
  Zentral im `GlobalExceptionHandler` (`common`), gültig für alle Controller.
  Validierungsfehler liefern zusätzlich ein `errors`-Objekt mit Feldname → Meldung.
  Im Frontend liest `api/errorMessage.ts` daraus das `detail`-Feld und unterscheidet zusätzlich
  den Fall „Server gar nicht erreichbar" (keine `response` am Axios-Fehler).
- **Validierungsmeldungen explizit auf Englisch** an den Annotationen. Ohne `message` liefert
  Hibernate Validator die Meldung in der Sprache des `Accept-Language`-Headers — eine API, deren
  Fehlertexte vom Aufrufer abhängen, ist für ein Frontend unbrauchbar. *Gilt auch für ein
  einzelnes `@NotBlank`*, das man leicht ohne Meldung stehen lässt.
- **Jedes Pflichtfeld braucht `@NotBlank`, auch ein Token.** Ohne die Annotation lief ein
  fehlendes Token ungeprüft in `SecureTokenUtil.hash(null)` und ergab eine 500, wo eine 400
  hingehört. Es gibt dafür jetzt einen Test.
- **Konfiguration & Secret-Handling:** Kein Geheimnis im Repository. Signatur-Secret und
  Mail-Zugangsdaten kommen ausschließlich aus Umgebungsvariablen — Platzhalter **ohne Default**
  (`${JWT_SECRET}`, `${MAIL_USERNAME}`, `${MAIL_PASSWORD}`). Fehlt eine, startet die Anwendung
  nicht (**Fail-Fast**). Gültigkeitsdauern sind kein Geheimnis und haben Defaults.
- **Typisierte Konfigurationsklassen** statt feldweiser Injektion: `JwtProperties`,
  `CookieProperties`, `CorsProperties`, `EmailProperties`, `PasswordResetProperties`. Eine
  Stelle, an der steht was konfigurierbar ist, automatische Umwandlung nach `Duration`, und ein
  Ort für die Validierung. Alle unter dem Präfix `handout-manager.`.
- **Sicherer Default, lokale Abweichung:** In `application.properties` stehen die
  *produktionstauglichen* Werte (`cookie.secure=true`), das Profil `local` überschreibt sie.
  `application-local.properties` wird **eingecheckt** — sie enthält kein Geheimnis, das außerhalb
  dieses Rechners etwas wert wäre (das Datenbank-Passwort darin ist dasselbe wie in der
  `docker-compose.yml`), und ohne sie kann niemand das Repo lokal betreiben.
  *Dokumentierte Ausnahmen:* SMTP-Host und -Port, die **Reset-URL** sowie die
  **Datasource-Zugangsdaten** stehen **nur** im Profil, nicht in der Hauptdatei. Der Grund ist nicht
  allein, dass es keinen produktionstauglichen Standard gibt — es ist die *Art*, wie ein
  geratener Standard scheitert. Ein falscher Mail-Host nimmt die Nachricht an und verliert sie;
  eine Reset-URL auf `localhost` verschickt Links, die niemand öffnen kann. Beides fällt beim
  Start nicht auf, sondern erst beim Benutzer. Ohne Wert startet die Anwendung dagegen gar nicht
  — das ist die laute Variante, und die ist hier die bessere.
  *Abgrenzung:* `cors.allowed-origins` behält seinen `localhost`-Default, obwohl es dieselbe
  Frontend-Adresse beschreibt — eine falsche Origin bricht sofort und sichtbar im Browser ab.
  Die Regel lautet also nicht „Frontend-Adressen haben keine Defaults", sondern „ein Default,
  dessen Fehler still bleibt, ist keiner". Ein Kommentar in beiden Dateien sagt das, damit es
  nicht wie ein Versehen aussieht.
  *Die Datasource kam später dazu, und sie hat die stärkste Begründung von allen.* Dort stand
  `spring.datasource.password=${DB_PASSWORD:secret}` — ein **Zugangsdatum mit Default**, also ein
  eingebautes Passwort für jeden, der die Umgebungsvariable vergisst. Jetzt stehen `url`,
  `username` und `password` nur im Profil `local`, und die Hauptdatei enthält dazu **keine Zeile**
  — nicht einmal einen Platzhalter. Das ist sogar einfacher als vorher: Spring Boot liest
  `SPRING_DATASOURCE_URL`, `SPRING_DATASOURCE_USERNAME` und `SPRING_DATASOURCE_PASSWORD` von sich
  aus aus der Umgebung, und weil kein Platzhalter mehr aufzulösen ist, brauchen die Tests nichts
  davon. *Aufgefallen beim Durchsehen der Git-Historie vor der Entscheidung, das Repo öffentlich
  zu machen* — die Historie war sauber, aber die eine Zeile stach heraus.
- **`server.error.include-stacktrace=never`** explizit gesetzt. Lokal überschreibt DevTools das
  mit eigenen Entwicklungs-Defaults; DevTools ist `optional` und nicht Teil des
  Produktions-Jars, dort greift die Einstellung also.

### Spring-Security-Konfiguration

- **`SecurityConfig` bewusst minimal gestartet** (stateless, `PasswordEncoder`, `/api/auth/**`
  offen, Rest authentifiziert, CSRF aus) und schrittweise erweitert.
- **Auth-Endpunkte unter `/api/auth/**`** — bewusst als Wildcard freigegeben, weil dort per
  Definition unauthentifizierte Aufrufe ankommen. Die zwei Reset-Endpunkte brauchten deshalb
  keine Änderung. Zusätzlich ist **`/error`** freigegeben: Springs interne Weiterleitung dorthin
  durchläuft die Sicherheitskette erneut, und ohne Freigabe wird aus jedem 404 oder 400 ein 403.
- **JWT-Filter über `@Component` + Konstruktor-Injektion**, eingehängt per `addFilterBefore`.
  Dazu eine `FilterRegistrationBean` mit `setEnabled(false)`: Spring Boot registriert
  Filter-Beans sonst zusätzlich in der Servlet-Filterkette, wo sie außerhalb der gewünschten
  Reihenfolge laufen.
- **CORS mit `allowCredentials(true)`** und dadurch zwingend konkreten Origins statt Wildcard
  (Browser-Regel, nicht Spring-Regel). `OPTIONS` muss unter den erlaubten Methoden stehen, sonst
  scheitert jeder Aufruf mit `Authorization`-Header an der Vorab-Anfrage.
- **CSRF bewusst deaktiviert**, nicht vergessen: Das Access-Token reist im
  `Authorization`-Header, den eine fremde Seite nicht setzen kann — header-basierte Auth ist
  CSRF-immun. Das Refresh-Cookie ist die einzige automatisch mitgeschickte Anmeldeinformation,
  und es ist durch `SameSite=Strict` geschützt. **Bedingung:** Das gilt nur, solange Frontend
  und Backend als dieselbe Site zählen. Auf einer anderen Domain muss `SameSite` auf `None`
  sinken — dann wird CSRF real und `/api/auth/refresh` braucht Token-Schutz.
- **Cookie-Pfad `/api/auth` und Endpunkte außerhalb davon.** Der Passwortwechsel liegt unter
  `/api/users`, *setzt* aber ein Cookie mit `Path=/api/auth`. Das Setzen funktioniert — der Pfad
  bestimmt nur, wohin der Browser das Cookie künftig *mitschickt*. Lesen könnte dieser Endpunkt
  das Cookie dagegen nicht; ein `@CookieValue` dort wäre nie gefüllt. *Im Browser nachgewiesen:*
  Nach einem Passwortwechsel auf der Einstellungsseite funktioniert der nächste Refresh.

### Integrationstests (`chore/integration-tests`)

Vier vertagte Lücken auf einmal geschlossen: Datenbankschicht, Kaskade beim Kontolöschen, der
Nachweis für `AFTER_COMMIT` und `@Async`, und die `JwtProperties`-Validierung.

**Schnelle und langsame Tests laufen getrennt.** Surefire führt `*Test` aus, Failsafe `*IT`.
`./mvnw test` bleibt damit die enge Schleife beim Entwickeln, `./mvnw verify` prüft alles. Die
Namenskonvention dafür stand schon im Cheatsheet, nur das Plugin fehlte.

- **Failsafe braucht *beide* Goals**, `integration-test` und `verify`. Das erste führt nur aus
  und schreibt Fehler weg, damit danach noch aufgeräumt werden kann; erst `verify` bricht den
  Build. Wer nur das erste einhängt, hat eine grüne Pipeline über roten Tests.
- **Die Testwerte für die Umgebungsvariablen stehen in `<properties>`**, nicht zweimal in den
  zwei Plugin-Blöcken. Liefen sie auseinander, scheiterte der Integrationstest an einem
  Kontextfehler, der über die Ursache nichts sagt.
- **Die CI brauchte keine Änderung** — der Backend-Job rief von Anfang an `verify` auf.

**Eine gemeinsame Basisklasse, `AbstractIntegrationTest`.** Sie hält die Annotationen, den
`TestRestTemplate`, den `JdbcTemplate`, den gemockten `EmailSender` und die Cookie-Übergabe.

- **Der Grund ist Kontext-Caching.** Spring hält einen Kontext pro *unterschiedlicher*
  Testkonfiguration, und an jedem Kontext hängt über `@ServiceConnection` ein eigener
  Datenbank-Container. Eine zusätzliche Property oder ein `@MockitoBean` in einer Unterklasse
  startet damit einen zweiten Kontext und einen zweiten Container. Deshalb steht beides in der
  Basisklasse — auch der Mail-Mock, den nur ein Test braucht.
- **Die Klasse ist `public`**, anders als die übrigen Testklassen: Die Integrationstests liegen
  bei dem, was sie prüfen (`auth`, `user`), und eine package-private Basisklasse im Basispaket
  wäre von dort nicht sichtbar.
- **Aufgeräumt wird mit `TRUNCATE … CASCADE` vor jedem Test.** `@Transactional` am
  Test wirkt hier *nicht*: Bei `RANDOM_PORT` läuft der Server in einem eigenen Thread mit eigener
  Verbindung, die Transaktion des Tests umfasst ihn nicht. Vor dem Test statt danach, damit ein
  gescheiterter Test seine Zeilen zum Nachsehen stehen lässt. `CASCADE` erwischt jede Tabelle
  mit Fremdschlüssel *auf* eine genannte Tabelle — aber nur in diese Richtung. *Korrigiert in
  `chore/project-integration-tests`:* Hier stand, `TRUNCATE user_account CASCADE` bleibe richtig,
  wenn `project` dazukommt. Falsch: `project` hat keinen Fremdschlüssel auf `user_account`, muss
  also selbst in der Liste stehen. Heute: `TRUNCATE user_account, project CASCADE`.
- **Das Refresh-Cookie wird von Hand weitergegeben**, und dabei muss alles hinter dem ersten
  Semikolon weg: Das sind `Set-Cookie`-Attribute (`Path`, `HttpOnly`, `SameSite`), und ein
  `Cookie`-Header darf nur das Namens-Wert-Paar tragen. Sonst schickt der Test `Path=/api/auth`
  als zweites Cookie mit.

**`RANDOM_PORT` mit `TestRestTemplate` statt `MockMvc`** — und es hat sich im ersten Lauf
bezahlt. Im Log steht `Filter disableAutoRegistration was not registered (disabled)`: Das ist die
`FilterRegistrationBean`, die verhindert, dass Spring Boot den JWT-Filter *zusätzlich* in die
Servlet-Kette hängt. Diese Zeile existiert nur in einem echten Container; `MockMvc` würde eine
Regression dort nie sehen.

**Geprüft wird auf dem Draht, nicht über die Produktions-DTOs.** Ein Test, der mit derselben
Klasse deserialisiert, mit der der Server serialisiert, bemerkt ein umbenanntes JSON-Feld nicht —
beide Seiten wären sich einig. Die Tests schicken `Map`-Bodies und lesen entweder den rohen Text
oder einen kleinen Record, der nur die gebrauchte Form beschreibt.

**Was die drei Durchstiche belegen:**

- **`AuthFlowIT`** — Registrierung gibt *keine* Tokens; Login liefert den Access-Token im Body
  und das Refresh-Token nur im Cookie, mit `HttpOnly`, `Path=/api/auth` und `SameSite`; Rotation
  entwertet das alte Cookie; Logout macht es wertlos; der geschützte Endpunkt antwortet ohne
  Token mit **401** (nicht 403 — das ist der `AuthenticationEntryPoint`) und gibt den
  Passwort-Hash nie heraus.
- **`AccountDeletionIT`** — die Kaskade. Erst wird geprüft, dass je eine Zeile in `refresh_token`
  und `password_reset_token` *existiert*; ohne diese zwei Zusicherungen wäre der Test auch auf
  einer leeren Datenbank grün und behauptete „gelöscht", wo „war nie da" gilt. Die
  Reset-Token-Zeile schreibt der Test direkt per SQL: Thema ist der Fremdschlüssel, nicht die
  Reset-Strecke.
- **`PasswordResetFlowIT`** — anfordern, Token aus der Mail-URL, einlösen, mit dem neuen Passwort
  anmelden und mit dem alten nicht; derselbe Link ein zweites Mal eingelöst gibt 400; bestehende
  Refresh-Tokens sind danach entwertet.

**Hier wird erstmals maschinell belegt, dass `AFTER_COMMIT` und `@Async` greifen.** Der Test
fängt den Aufruf am gemockten `EmailSender` mit `verify(mock, timeout(2000))` ab. Ein
gewöhnliches `verify` würde scheitern: Der Listener läuft nach dem Commit auf dem Mail-Pool, der
Aufruf ist also noch nicht passiert, wenn die HTTP-Antwort da ist. Genau dieses Warten ist der
Nachweis.

**`JwtProperties` — zwei Funde aus einem Test.**

- **`@Size` lässt `null` durch.** Jakarta Validation prüft eine Größe nur, wenn ein Wert da ist.
  Dass ein fehlendes Secret den Start verhindert, lag also allein am Platzhalter `${JWT_SECRET}`
  ohne Default — eine ganz andere Mechanik in einer anderen Datei. Jetzt steht zusätzlich ein
  `@NotBlank` an der Zeile.
- **Die Standard-Meldung folgt der JVM-Sprache.** Im Testlauf stand „Größe muss zwischen 44 und
  2147483647 sein" — deutsch, weil der Rechner auf `de_AT` läuft. Die Regel „Validierungsmeldung
  explizit auf Englisch" stand dokumentiert und war hier verletzt; aufgefallen ist es erst, weil
  ein Test die Meldung angesehen hat. Die beiden negativen Tests prüfen jetzt den Meldungstext
  mit, damit ein entferntes `message` rot wird statt still übersetzt.
- **Geprüft wird die Grenze, nicht ein beliebiger Falschwert:** 43 Zeichen gegen 44. Ein Test mit
  „viel zu kurz" wäre auch grün, wenn die Grenze bei 32 läge.
- *Nebenbei:* Der Feldname steht in der **Ursache** der Exception, nicht in der obersten
  Meldung — `getFailure().rootCause()` statt `getFailure()`. Die erste Fassung des Tests war
  deshalb rot, obwohl die Validierung längst griff.

**`UserDetailsServiceAutoConfiguration` ist abgeschaltet — für Produktion.** Der volle Kontext
legt keinen In-Memory-Benutzer mehr an. In den `@WebMvcTest`-Schnitten steht `Using generated
security password` weiterhin im Log: Ein Schnitt baut seine eigene Autokonfigurationsliste und
übernimmt den `exclude` der Anwendungsklasse nicht. Bewusst so gelassen — das ist eine
Testvorrichtung, nicht die Anwendung.

### Validierungstests (`chore/validation-tests`)

Die letzte Testlücke: Bean Validation an den Endpunkten und die drei Einstellungs-Komponenten.

**Je Endpunkt ein Test „Pflichtfeld leer ergibt 400", nicht einer je Feld.** Geprüft wird, *dass
die Annotation dran ist* — dass Bean Validation funktioniert, ist nicht unsere Zusage. Der Anlass
war konkret: Das fehlende `@NotBlank` am Reset-Token erzeugte eine 500, wo eine 400 hingehört.

- **Der Meldungstext wird mitgeprüft**, nicht nur der Statuscode. Fehlt an einer Annotation das
  `message`, liefert Hibernate Validator die Meldung in der Sprache des Aufrufers — genau der
  Fund aus `JwtProperties`. Ein Test auf den englischen Text wird dann rot, einer auf
  `.exists()` nicht.
- **„Leer" und „falsch" sind zwei verschiedene Tests.** `@Email` lässt einen leeren String
  durch — geprüft wird nur, was da ist. Eine leere Adresse ergibt also „Email is required", eine
  falsche „Email must be a valid address".
- **„Kein Passwort" und „falsches Passwort" sind zwei verschiedene Wege.** Ein falsches
  antwortet 403 aus dem Service, ein fehlendes 400 aus der Validierung, und es darf den Service
  gar nicht erreichen. Vorher war in allen drei Endpunkten nur der erste Fall geprüft.
- **Bewusst nicht getestet:** die `@Size(max = 255)`-Grenzen (eine 256 Zeichen lange Adresse im
  Test ist Lärm ohne plausiblen Fehlerfall; die Spaltenbreite stimmt mit der Annotation überein)
  und ein leeres `newPassword` — siehe die Ungenauigkeit unten.

**Eine Asymmetrie, die Absicht ist:** `LoginRequestDTO` trägt nur `@NotBlank`, kein `@Email` und
kein `@Size`. Die Registrierung speichert die Adresse und verschickt Mail dorthin, muss sie also
prüfen; der Login *vergleicht* nur. Eine syntaktisch falsche Adresse findet dort schlicht kein
Konto und ergibt 401 — dieselbe Antwort wie ein falsches Passwort, also auch keine
Enumerationshilfe. Mit `@Email` bekäme „abc" eine 400 und damit eine *andere* Antwort als eine
gültige, unbekannte Adresse: kein Leck, aber auch kein Gewinn.

**Eine bekannte Ungenauigkeit:** Treffen zwei Constraints dasselbe Feld — ein leeres
`newPassword` verletzt `@NotBlank` *und* `@Size` —, hält die Feld→Meldung-Abbildung im
`GlobalExceptionHandler` nur eine der beiden, und welche gewinnt, legt Hibernate Validator nicht
fest. Beide Annotationen sind trotzdem richtig: `@Size(min = 8)` lässt `null` durch, `@NotBlank`
fängt es. Deshalb gibt es für diesen Fall keinen Test — ein Test auf den Meldungstext wäre dort
launisch.

**Ein Fehlertyp, der in drei Branches hintereinander aufgetreten ist:** zwei Parameter desselben
Typs, deren Vertauschen **kompiliert**.

| Aufruf | Folge beim Vertauschen |
|---|---|
| `sendPasswordReset(recipient, resetUrl)` | Token im Empfängerfeld, Adresse als Link |
| `changePassword(password, newPassword)` | das neue Passwort als aktuelles gesendet |
| `updateUserName(password, userName)` | der Benutzername als Passwort gesendet |

Kein Compiler und kein Typ-Check sagt dazu etwas, und keine der drei Folgen erzeugt eine
Fehlermeldung — sie erzeugen falsche Daten. Jeder dieser Aufrufe hat deshalb einen Test, der
nichts anderes tut, als die Reihenfolge festzunageln. Die Regel steht im Cheatsheet.

**Die drei Komponententests** prüfen Verhalten, nicht Markup: Argumentreihenfolge an den Store,
Leeren der Felder nach Erfolg, und — der wichtigste — **Fehler ohne Erfolgsmeldung**. Das war der
Fehler, den der geteilte `errorMessage` im Store verursacht hatte: Eine Action, die ihren Fehler
selbst fängt, kann dem Aufrufer nichts mitteilen, und die Ansicht zeigte die Bestätigung auch
nach einer 403. Bei `DeleteAccountSection` kommt dazu, dass nach einem Fehlschlag **nicht**
navigiert werden darf — sonst landet der Benutzer auf der Login-Seite mit „Konto gelöscht",
während das Konto noch existiert.

*Korrektur zum früheren Plan:* Dort stand als Ziel „ein Fehler im Lösch-Abschnitt erscheint nicht
über dem Namensformular". Diese Aussage ist hinfällig, seit `errorMessage` aus dem Store heraus
ist und die Seite in drei Komponenten zerfällt — jede hält ihr eigenes Ref, Übersprechen ist
strukturell unmöglich. Ein Test dazu hätte nur die aktuelle Struktur festgenagelt.

**Gemockt wird das Store-Modul, nicht `httpClient`.** Die Aussagen betreffen das Verhalten der
Komponente bei erfüllter oder abgewiesener Action; was der Store über Axios tut, hat
`userStore.spec.ts`. Folge, die man leicht übersieht: **kein `setActivePinia`** — das Modul
selbst ist ersetzt, es gibt keine Store-Instanz, die eine Pinia bräuchte. Die Regel „Pinia
zweimal bereitstellen" gilt nur, wenn der echte Store läuft. `extractErrorMessage` bleibt dagegen
echt, damit der Standardtext der Komponente mitgeprüft wird.

### CI (GitHub Actions)

Vorgezogen vor die Benutzerverwaltung, damit alle folgenden Branches von Anfang an geprüft
werden. **Zwei parallele Jobs** (Backend, Frontend) statt eines langen — das Ergebnis ist
schneller da und die Fehlerquelle sofort sichtbar. `concurrency` mit `cancel-in-progress`
bricht überholte Läufe desselben Branches ab.

Fallstricke, die beim Einrichten Zeit gekostet haben:

- **`defaults.run.working-directory` gilt nicht für `uses:`-Schritte.** Die Cache-Action braucht
  daher ein explizites `cache-dependency-path`, sonst findet sie die Lock-Datei nicht.
- **Das Executable-Bit auf `mvnw`** steht im Git-Index, nicht im Dateisystem des Runners. Unter
  Windows entwickelt, fehlt es — `./mvnw: Permission denied`. Einmalig mit
  `git update-index --chmod=+x backend/mvnw` setzen.
- **`postgres:latest` festnageln** (`postgres:18`). Ein gleitender Tag macht aus einem grünen
  Lauf irgendwann einen roten, ohne dass sich der Code geändert hat.
- **Was der Produktionskonfiguration bewusst fehlt, muss der Testlauf mitbringen — auf zwei
  getrennten Wegen.** Umgebungsvariablen (`JWT_SECRET`, `MAIL_USERNAME`, `MAIL_PASSWORD`) über
  die Surefire-Konfiguration (`<environmentVariables>`), **nicht** über eine
  `src/test/resources/application.properties`: Eine gleichnamige Datei dort *ersetzt* die
  Hauptdatei, statt sie zu ergänzen — damit wären `ddl-auto=validate` und alle anderen
  Einstellungen still verschwunden. Properties, die nur im Profil `local` stehen (SMTP-Host,
  Reset-URL), über `@SpringBootTest(properties = …)` an der Testklasse: Der Kontext-Test läuft
  ohne aktives Profil und sieht die Profildatei nicht. *Dreimal nacheinander aufgelaufen*, weil
  jeder fehlende Wert denselben Fehler erzeugt und immer nur der erste sichtbar ist — nach jedem
  Fix scheitert der Kontext an der nächsten Lücke.
- **`Failed to load ApplicationContext` ist ohne Ursachenkette nicht diagnostizierbar**, und die
  Kette steht nicht dort, wo man sie sucht. Die Zusammenfassung am Ende des Logs nennt nur die
  Hülle; die eigentliche Meldung (`UnsatisfiedDependencyException`, `APPLICATION FAILED TO
  START`) steht **oben** im Log, weil `BackendApplicationTests` im Basis-Package liegt und damit
  als erste Testklasse läuft. Wer nur das Ende liest, rät.
- **`run-s "lint:*"` zieht alles mit, was so heißt.** Ein zusätzliches Skript `lint:ci` lief
  dadurch im normalen Lint-Durchlauf mit und verschluckte den Exit-Code. Umbenannt zu
  `lint-ci`.
- **Der Lint-Durchlauf hat eigene Regeln**, die der `type-check` nicht kennt: `vi.fn()` braucht
  einen Typparameter, `toThrow` ein Argument. Beides erst in der CI aufgefallen.

**Lokal, nicht in der CI:**

- **`JAVA_HOME` muss auf das Projekt-JDK zeigen.** `./mvnw` richtet sich danach, nicht nach dem
  in IntelliJ eingestellten JDK — und `java` auf dem PATH kann eine ältere Version sein. Symptom:
  `Fehler: Releaseversion 25 nicht unterstützt`, obwohl die IDE sauber kompiliert. Prüfen mit
  `./mvnw -v`; dort muss hinter `Java version:` die 25 stehen. In der CI kein Thema, dort setzt
  `setup-java` die Version explizit.
- **PowerShell zerlegt `-D`-Argumente am Punkt.** `./mvnw verify -Dit.test=AuthFlowIT` kommt als
  zwei Argumente an, und Maven sucht dann eine Lebenszyklus-Phase `.test=AuthFlowIT`. In
  Anführungszeichen bleibt es zusammen: `"-Dit.test=AuthFlowIT"`. In `cmd` und in der CI nicht
  nötig.
- **Docker Desktop muss laufen**, sonst findet Testcontainers keinen Socket.

**Spring Boot 4 hat die Klassen in eigene Module umsortiert**, und das kostet Zeit, wenn man
Importpfade aus dem Gedächtnis schreibt. Drei Fälle allein in dieser Branch:

- `UserDetailsServiceAutoConfiguration` liegt in
  `org.springframework.boot.security.autoconfigure` — ohne das `servlet`-Unterpaket aus Boot 3.
- `TestRestTemplate` liegt in `org.springframework.boot.resttestclient`. Daneben existiert ein
  Paket `org.springframework.boot.restclient.test`, das etwas anderes ist; die
  IDE-Vervollständigung bietet beide an.
- **Die `TestRestTemplate`-Bean wird nicht mehr von allein registriert.** Nötig sind *zwei*
  Dinge, und jedes allein scheitert anders: `@AutoConfigureTestRestTemplate` an der Basisklasse
  aktiviert `TestRestTemplateTestAutoConfiguration`, und die baut auf `RestTemplateBuilder` aus
  `spring-boot-starter-restclient` (Test-Scope) auf. Ohne den Starter scheitert der Kontext mit
  `NoClassDefFoundError`, ohne die Annotation fehlt die Bean. In zwei Durchläufen
  auseinandergenommen; ein Kommentar in der `pom.xml` hält das Paar zusammen.

Lehre daraus: Bei Spring-Klassen unter Boot 4 nachsehen statt auf Boot-3-Pfade verlassen.

### Projekte (`feature/project-backend`, MVP-Schritt 2)

**Arbeitsweise dieser Branch:** pro Endpunkt drei Schritte mit je einem Commit — Endpunkt samt
Postman-Prüfung, Unit-Tests, Controller-Tests —, dann der nächste Endpunkt. Die Doku wird am
Ende der Branch gebündelt nachgezogen. Integrationstests kommen in einen eigenen Branch nach dem
Frontend.

**Fünf Endpunkte unter `/api/projects`:**

| Methode | Pfad | Erfolg | Wer darf |
|---|---|---|---|
| `POST` | `/api/projects` | 201 mit `ProjectResponseDTO` | jeder angemeldete Benutzer |
| `GET` | `/api/projects` | 200 mit Liste, auch leer | jeder, sieht nur eigene Mitgliedschaften |
| `GET` | `/api/projects/{projectId}` | 200 mit `ProjectResponseDTO` | jedes Mitglied |
| `PATCH` | `/api/projects/{projectId}/name` | 200 mit `ProjectResponseDTO` | nur `GAME_MASTER` |
| `DELETE` | `/api/projects/{projectId}` | 204 | nur `GAME_MASTER` |

`ProjectResponseDTO` enthält `id`, `name` und die **eigene** `membershipRole` — für Übersicht,
Einzelabruf und Umbenennen dieselbe Form.

#### Datenmodell und Besitz

- **Besitz hängt an der Membership, nicht am Projekt.** `project` bleibt ohne Besitzer-Spalte;
  „gehört ihm“ heißt „ist `GAME_MASTER` in diesem Projekt“. Die Rolle trägt die Information
  ohnehin, und eine dritte Rolle (etwa Co-Spielleiter) bräuchte später keinen Umbau. Aus
  demselben Grund liefert die Antwort die **Rolle** und kein Ja/Nein-Feld „ist Ersteller“.
- **Anlegen schreibt zwei Zeilen in einer Transaktion.** `@Transactional` sitzt am
  `ProjectService`, weil er beide Schritte zusammen ausführt; ein Repository kennt nur seine eine
  Tabelle. Der `MembershipService` läuft in derselben Transaktion mit (eigene Bean, also über den
  Proxy). Schlägt die Membership fehl, rollt das Projekt zurück — es kann kein verwaistes
  Projekt ohne Besitzer entstehen. *Bewusst nicht getestet:* Ein Integrationstest bräuchte einen
  fehlschlagenden Mock und damit einen zweiten Kontext samt zweitem Container.
- **Weitergearbeitet wird mit dem Rückgabewert von `save`.** Bei einem neuen Objekt ist es
  dasselbe, bei einem bestehenden liefert `save` eine andere Instanz. Die Gewohnheit verhindert,
  beim Ändern mit einer veralteten Instanz weiterzuarbeiten.
- **Der Nickname ist optional, und leer heißt `null`.** Die Normalisierung (`null`, `""` und
  reiner Leerraum → `null`, über `isBlank()`) liegt im `MembershipService`, weil dort Anlegen und
  später Ändern zusammenlaufen. Ein gespeicherter Ersatztext („Spielleiter“) wurde verworfen: Die
  Datenbank könnte dann „bewusst so gewählt“ nicht von „nichts angegeben“ unterscheiden, und es
  wäre deutscher Inhalt in einer sonst englischen Anwendung. Die Anzeige entscheidet das Frontend
  — geplant ist, ohne Nickname den **Benutzernamen** zu zeigen. Das Backend liefert dafür
  Nickname und Benutzername **getrennt**, damit später auch beides zusammen angezeigt werden kann.
- **Kein Datum in der Übersicht.** Gewollt war „letzte Änderung am Inhalt“, aber Inhalt gibt es
  erst ab Schritt 4. `updated_at` an `project` ändert sich nur beim Umbenennen und hätte eine
  aktiv bespielte Kampagne als „seit Monaten unverändert“ gezeigt. Lieber kein Feld als ein
  falsches.

#### Zugriff: 404 gegen 403

- **Fremd und unbekannt sehen exakt gleich aus.** Beide Fälle werfen dieselbe
  `ProjectNotFoundException`, der Handler setzt einen festen Titel „Project not found“, die
  Unterscheidung („no membership found“ mit `userId` und `projectId`) steht nur im Log. Damit ist
  der Endpunkt kein Werkzeug, um herauszufinden, welche Projekt-IDs existieren — dieselbe Linie
  wie bei der Benutzer-Enumeration in Auth. GitHub macht es bei privaten Repositories genauso.
- **Ein Mitglied ohne Recht bekommt 403**, nicht 404. Es kennt das Projekt bereits, ein 404
  würde nichts verbergen, sondern lügen. Und 403 löst im Frontend keinen Refresh aus.
- **Die Prüfung liegt in drei privaten Hilfsmethoden** im `ProjectService`:
  `findMembershipOrThrow` (404), `requireGameMaster` (403) und `findProjectOrThrow` (404).
  Herausgezogen, als dieselbe Zeile zum dritten Mal auftauchte. Der zweite 404-Fall in
  `findProjectOrThrow` ist durch den Fremdschlüssel praktisch unerreichbar und bleibt als
  Absicherung stehen.
- **Die Projekt-ID im Pfad ist kein Sicherheitsproblem.** Fortlaufende IDs lassen sich
  durchprobieren; die Sicherheit hängt nicht an ihrer Geheimhaltung, sondern an der
  Membership-Prüfung. Der klassische Fehler wäre ein `findById` ohne diese Prüfung (**IDOR**,
  Insecure Direct Object Reference). *Restinformation:* Fortlaufende IDs verraten grob, wie viele
  Projekte es gibt — siehe offene Punkte.
- **`ProjectAccessDeniedException` statt `AccessDeniedException`**, weil Spring Security eine
  gleichnamige Klasse mitbringt und beim Import irgendwann die falsche gegriffen würde.

#### Übersicht ohne N+1

`getProjectsForUser` holt die Memberships, sammelt deren Projekt-IDs und lädt alle Projekte mit
**einem** `findAllById`. Über eine Map ID → Projekt wird jede Membership ihrem Projekt
zugeordnet; Name kommt aus dem Projekt, Rolle aus der Membership. **Immer zwei Abfragen**, egal
ob 2 oder 200 Projekte. Pro Membership einzeln zu laden wären bei 20 Projekten 21 Abfragen.
Der Test liefert die Projekte absichtlich in umgekehrter Reihenfolge, damit belegt ist, dass die
Zuordnung über die Map läuft und nicht über die Position.

#### Löschen und Kaskade

- **Projekt löschen**: Prüfung wie beim Umbenennen, dann `delete`. Membership und später
  Resources und Permissions räumt die Datenbank über die Kaskade aus V9 ab. `findById` plus
  `delete` statt `deleteById`, damit ein fehlendes Projekt die eigene 404 auslöst statt
  stillschweigend nichts zu tun.
- **Kontolöschen** ruft `projectService.deleteProjectsOwnedBy(userId)` **nach** der
  Passwortprüfung und **vor** `userRepository.delete`, alles in einer Transaktion. Die Methode
  filtert die Memberships auf `GAME_MASTER` und löscht die Projekte mit **einem**
  `deleteAllByIdInBatch` — `deleteAllById` würde jedes Projekt einzeln laden und löschen.
  Eine leere Liste ist harmlos, kein Sonderfall nötig.
- **Warum das Kontolöschen in diese Branch gezogen wurde**, obwohl es zuerst auf Schritt 3
  vertagt war: Vor V9 hat der Fremdschlüssel `membership.user_id` das Löschen eines Kontos mit
  Membership **blockiert** (eine 500, aber nichts kaputt). Seit V9 kaskadiert er — ohne die
  Erweiterung verschwände die Membership still, und das Projekt bliebe **für immer ohne
  Besitzer** stehen. V9 hat aus einem lauten Fehler einen stillen gemacht, also musste die
  Erweiterung mit V9 zusammen kommen.
- **Folge für Spieler (ab Schritt 3):** Sie verlieren mit dem Konto des Spielleiters die ganze
  Kampagne ohne Vorwarnung. Spätestens dann muss der Lösch-Dialog der Einstellungsseite das
  deutlich sagen.

#### Flyway V9 — `V9__add_on_delete_rules.sql`

V3 bis V5 hatten **kein** `ON DELETE` an den Fremdschlüsseln. In PostgreSQL heißt das:
Löschen wird blockiert, solange eine Zeile darauf zeigt. Das war ein **echter Fehler im
bestehenden Code** — das Kontolöschen eines Benutzers mit Membership scheiterte mit einer 500.
`AccountDeletionIT` hat das nicht bemerkt, weil der Testbenutzer keine Membership hatte.

- **Korrektur als neue Migration**, die alten bleiben unangetastet: Flyway prüft Prüfsummen und
  bricht beim Start ab, wenn eine ausgeführte Migration verändert wurde.
- **PostgreSQL kann `ON DELETE` eines bestehenden Fremdschlüssels nicht ändern.** Je Constraint
  ein `ALTER TABLE … DROP CONSTRAINT …, ADD CONSTRAINT …` in **einer** Anweisung, damit die
  Tabelle keinen Moment ohne Fremdschlüssel dasteht. Die Constraint-Namen bleiben gleich.
- **Fünf Fremdschlüssel kaskadieren:** `membership.user_id`, `membership.project_id`,
  `resource.project_id`, `permission.user_id`, `permission.resource_id`.
- **Eine Kaskade wirkt nur, wenn jedes Glied kaskadiert.** In der ersten Fassung fehlte das
  `ON DELETE CASCADE` an den beiden `permission`-Schlüsseln. Projekt löschen wäre dann an
  `fk_permission_resource_id` gescheitert — sobald es Freigaben gibt, also erst in Schritt 5, als
  500 an einer Stelle, an der niemand die Ursache sucht.
- **`resource.created_by` bleibt bewusst blockierend.** Er sagt „wer hat das geschrieben“, nicht
  „wem gehört es“. Solange nur der Spielleiter Resources anlegt und seine Projekte beim
  Kontolöschen vorher verschwinden, kann die Sperre nie greifen. Bricht die Annahme doch, scheitert
  die Kontolöschung laut, statt still Daten zu verändern. Übertragen an den neuen Besitzer wurde
  verworfen — die Angabe wäre danach falsch. Geplant ist später `ON DELETE SET NULL` (siehe
  offene Punkte).

#### Bekannte Einschränkung

**Projekt anlegen mit gelöschtem Konto ergibt eine 500.** Ein Access-Token gilt nach dem
Kontolöschen noch bis zu 15 Minuten, etwa in einem zweiten Tab. Legt man damit ein Projekt an,
schlägt der Fremdschlüssel der Membership zu. Die Transaktion rollt sauber zurück, es bleibt
nichts Kaputtes — nur der Statuscode ist falsch. Bewusst akzeptiert: selten, schützt keine
Daten. Notiert, damit eine solche 500 im Log nicht rätselhaft ist.

#### Was die Tests absichern

- **`MembershipServiceTest`** (4): `null` und reiner Leerraum werden `null`, ein echter Name mit
  Leerzeichen bleibt Zeichen für Zeichen erhalten, alle vier Werte landen im richtigen Feld —
  mit verschiedenen Werten für `USER_ID` und `PROJECT_ID`, damit ein Vertauschen im Konstruktor
  der Entity auffällt.
- **`ProjectServiceTest`** (16): Anlegen ruft `createMembership` mit der ID des **gespeicherten**
  Projekts und `GAME_MASTER`; Übersicht nimmt die Rolle aus der Membership und lädt alles in
  einer Abfrage (`findAllById` einmal, `findById` nie); Einzelabruf, Umbenennen und Löschen je mit
  Erfolg, 404 und 403, bei den Fehlerfällen mit `never()` auf `save` bzw. `delete`;
  `deleteProjectsOwnedBy` löscht bei gemischten Rollen nur das Spielleiter-Projekt.
- **`ProjectControllerTest`** (18): Statuscodes je Endpunkt (201, 200, 204, 400, 403, 404, 401),
  Felder auf dem Draht, Validierung mit englischem Meldungstext, `verifyNoInteractions` bei 400
  und 401.
- **`UserServiceTest`** (erweitert): erst Projekte, dann Benutzer löschen (`InOrder`); bei falschem
  Passwort wird `deleteProjectsOwnedBy` nie aufgerufen.

**Testwerte, die einen falschen Code sichtbar machen.** Mehrere Tests nutzen absichtlich
`PLAYER`: Die erste Fassung von `getProject` setzte die Rolle fest auf `GAME_MASTER`, und ein Test
mit `GAME_MASTER` wäre dagegen grün geblieben. Ebenso trägt die Exception im 403-Controller-Test
einen anderen Text als der erwartete Titel — sonst bliebe der Test grün, wenn der Handler
später `e.getMessage()` als Titel übernähme.

### Projekte im Frontend (`feature/project-frontend`, MVP-Schritt 2)

**Seiten und Routen:**

| Pfad | Name | View | Inhalt |
|---|---|---|---|
| `/projects` | `projects` | `ProjectsView` | alle Projekte als `ProjectCard`, Button „New project“ öffnet den Dialog |
| `/projects/:projectId` | `project` | `ProjectView` | Name und eigene Rolle, Zahnrad klappt die Einstellungen auf (nur Spielleiter) |

Beide Routen tragen `requiresAuth`. Die Navbar hat einen Eintrag „Projects“; ihre jetzige Form
ist ein Entwicklungsstand.

#### Zustand: `projectStore`

- **`projects` für die Liste, `currentProject` für die Detailseite.** Die Liste startet als `[]`,
  nicht `null`: „keine Projekte“ ist eine leere Liste, und jede Ansicht läuft ohne `null`-Prüfung
  darüber.
- **Eine Action pro Endpunkt, und jede übernimmt die Antwort** statt nachzuladen: Anlegen fügt
  hinzu, Umbenennen ersetzt, Löschen entfernt. Jede Ansicht ist danach ohne weiteren Request
  aktuell. Der Store ändert sich erst **nach** dem `await` — schlägt der Request fehl, bleibt er
  unverändert.
- **`createProject` gibt `response.data` zurück**, nicht `currentProject.value`. Beides ist
  dasselbe Objekt, aber `currentProject` hat den Typ `ProjectResponse | null`, und der Aufrufer
  bräuchte für die Weiterleitung eine `null`-Prüfung, die nie greifen kann.
- **Einträge werden über ihre `id` gefunden, nie über ihre Position.** Die erste Fassung schrieb
  `projects.value[projectId] = …` und `splice(projectId, 1)` — bei IDs 7 und 12 landet ein
  umbenanntes Projekt an Position 12, und gelöscht wird ein anderes. Heute: `findIndex` mit
  Prüfung auf `-1` beim Umbenennen, `filter` beim Löschen. Die Prüfung ist nötig, weil das Projekt
  fehlen kann (Detailseite direkt über die URL geöffnet, Liste nie geladen): `projects.value[-1]`
  legt still eine Eigenschaft `"-1"` an, und `splice(-1, 1)` entfernt das **letzte** Element.
- **Die Liste lädt die Ansicht, die sie braucht**, beim Öffnen — nicht `bootstrap()`. Drei
  Gründe: `bootstrap()` läuft nur beim Neuladen, nicht nach dem Login; jeder Request dort
  verlängert den weißen Bildschirm beim Start; und ab Schritt 3 sieht man neue Einladungen ohne
  Neuladen. Beim Profil war `bootstrap()` richtig, weil die Navbar es auf jeder Seite braucht.
- **Alle Stores werden zentral in `clearSession` geleert.** Vorher leerte nur `logout` das Profil;
  `restoreSession` im Fehlerfall und der Interceptor nach einem gescheiterten Refresh riefen nur
  `clearSession` und ließen Profil und — jetzt — Projekte des vorigen Benutzers stehen. Seit dem
  Umbau laufen Logout, Kontolöschen und Refresh-Fehlschlag über eine Stelle, und ein künftiger
  Store wird an genau einer Stelle ergänzt. Die Stores werden innerhalb der Funktion geholt, nicht
  auf Modulebene (Importzirkel).

#### Anlegen

- **Ein natives `<dialog>` mit `showModal()`**, kein eigenes Overlay mit `z-index`. Der Browser
  legt es in den „Top Layer“, sperrt den Hintergrund, setzt den Fokus hinein, schließt bei Escape
  und gibt den Fokus danach an den Button zurück — alles, was ein selbstgebauter Dialog von Hand
  nachbauen müsste und dessen Fehlen per Tastatur oder Screenreader still kaputt wäre. Die erste
  Fassung war ein aufklappendes Formular in der Seite; der Wechsel kam aus der Gestaltung.
- **Das Formular steht mit `v-if` im Dialog**, gesteuert über `isCreateFormOpen`, das beim `close`-
  Event auf `false` geht. Das `<dialog>` selbst verlässt das DOM nie; ohne `v-if` stünden beim
  nächsten Öffnen die alten Eingaben und Fehler noch drin. Das `close`-Event feuert auch bei Escape.
- **`aria-labelledby`** am Dialog zeigt auf die Überschrift im Formular, **`aria-haspopup="dialog"`**
  am Button. Abbrechen meldet das Formular per `emit('cancel')`; den Dialog schließt die View.
- **Nach dem Anlegen geht es direkt auf die Detailseite** des neuen Projekts, mit der `id` aus der
  Antwort. Navigation gehört in die Komponente, nicht in den Store.
- **`ProjectNameField` und `ProjectNickNameField`** als fachliche Felder über `FormField`. Beide mit
  `autocomplete="off"`: `name` hieße „vollständiger Name einer Person“, `nickname` „dein eigener
  Spitzname“ — der Browser schlüge sonst den Namen des Benutzers als Projektnamen vor. Der Nickname
  ist nicht `required`, weil leer im Backend zu `null` wird.

#### Detailseite

- **Router-Parameter sind Strings.** `Number(route.params.projectId)` wandelt um, und
  `Number.isInteger(…) && > 0` erkennt `/projects/abc` (ergibt `NaN`). Eine ungültige ID wird **ohne
  Request** wie eine 404 behandelt — für den Benutzer sind „falsche URL“, „gibt es nicht“ und „gehört
  einem anderen“ dasselbe: „Project not found.“ mit Link zurück zur Übersicht.
- **Template-Reihenfolge: laden, Fehler, Projekt.** Im Store kann von vorher noch ein anderes Projekt
  in `currentProject` stehen; schlägt das Laden fehl, bleibt es dort. Weil der Fehler vor dem Projekt
  geprüft wird, ist ein veraltetes Projekt nie zu sehen. `v-else-if="projectStore.currentProject"`
  statt `v-else`, damit TypeScript darunter weiß, dass es nicht `null` ist.
- **Die Rolle als lesbarer Text** über `formatMembershipRole` in `utils/`, mit einem
  `Record<MembershipRole, string>` — kommt eine Rolle dazu, meldet TypeScript die fehlende
  Beschriftung. Herausgezogen, als die Übersetzung an der zweiten Stelle gebraucht wurde.

#### Einstellungen

- **Eine Hülle `ProjectSettings`** mit `RenameProjectSection` und `DeleteProjectSection` darin — nach
  der Regel „ein Formular, eine Komponente“, und weil die `ProjectView` mit Mitgliedern und Resources
  noch wächst: Sie hängt nur eine Komponente mit einem `v-if` für den Spielleiter ein. Eine eigene
  Route `/projects/:projectId/settings` wurde verworfen.
- **Aufgeklappt über einen Zahnrad-Button** (eigenes SVG). Ein reiner Symbol-Button braucht
  `aria-label`, das SVG `aria-hidden="true"`; dazu `aria-expanded` und `aria-controls` auf die
  `id` der Hülle. Hier ist `aria-expanded` richtig, anders als beim Dialog-Button.
- **Ausblenden für Spieler ist Bequemlichkeit, keine Sicherheit** — die Sperre ist das 403 im
  Backend.
- **Umbenennen** befüllt das Feld mit `ref(props.project.name)` vor — eine einmalige Kopie, keine
  Verknüpfung, sonst überschriebe der Store die Eingabe beim Tippen. Die Überschrift der Seite
  aktualisiert sich von selbst, weil `renameProject` `currentProject` neu setzt.
- **Löschen nur nach Eintippen des Projektnamens** (wie GitHub beim Repository), exakter Vergleich
  inklusive Groß- und Kleinschreibung. Erwogen und verworfen: eine bloße Rückfrage (wird
  irgendwann blind weggeklickt) und ein Passwort (Backend-Umbau, Löschen wäre die einzige
  Projekt-Aktion mit Passwort, und derselbe Endpunkt hätte zwei verschiedene 403-Gründe). Das
  Risiko ist hier das Versehen, nicht der Angreifer. Danach geht es zur Startseite.
- **Meldungen mit `role="alert"` (Fehler) und `role="status"` (Bestätigung)**, damit ein
  Screenreader sie ansagt, obwohl der Fokus sich nicht bewegt. Einschränkung: Ein `status`, der per
  `v-if` erst eingefügt wird, sagen manche Screenreader nicht zuverlässig an.
- **Überschriften-Ebenen über Komponentengrenzen:** `<h1>` ist der Projektname, `<h2>` „Settings“
  in der Hülle, `<h3>` in den Abschnitten.
- **Doppelte `id` durch durchfallende Attribute** — gefunden beim Review: `id="project-settings"`
  stand an der Komponente in der View *und* an der `<section>` in der Hülle; ein Attribut an einer
  Komponente fällt auf ihr äußerstes Element durch, also gab es die `id` zweimal. Ebenso trug die
  Hülle zuerst die Layout-Klassen einer Seite (`min-h-[calc(100vh-3.5rem)]`), obwohl sie in einer
  Seite steckt.

#### Was die Tests absichern

16 neue Tests, Stand 38 im Frontend. Gemockt wird bei den Komponenten das Store-Modul und
`vue-router`, beim Store `httpClient`; `extractErrorMessage` bleibt echt.

- **`projectStore.spec.ts`** (6): Name und Nickname in dieser Reihenfolge; Umbenennen ersetzt über
  die `id` (IDs 7 und 12, absichtlich ungleich ihren Positionen); Umbenennen eines Projekts, das
  nicht in der Liste steht, lässt die Liste unverändert — geprüft auch mit `Object.keys`, weil
  `toEqual` eine Eigenschaft `"-1"` am Array übersehen würde; Löschen entfernt nur das richtige;
  ein fehlgeschlagenes Löschen ändert nichts; `clearProjects` leert beide Felder.
- **`DeleteProjectSection.spec.ts`** (3): Button bleibt bei abweichender Großschreibung gesperrt;
  Erfolg löscht dieses Projekt und navigiert zur Startseite; Fehlschlag navigiert **nicht**.
- **`CreateProjectForm.spec.ts`** (4): Argumentreihenfolge; Weiterleitung auf die **zurückgegebene**
  ID (99, kommt sonst nirgends vor); Fehlschlag ohne Navigation; Abbrechen meldet `cancel` und ist
  ein `type="button"`.
- **`RenameProjectSection.spec.ts`** (3): Vorbefüllung und Argumente; Bestätigung nach Erfolg;
  Fehler **ohne** Bestätigung.

**Zwei Gegenproben, die zuerst nichts gefunden haben** — beide Male lag es am Test bzw. an der
Anleitung, nicht am Code:

- **Abbrechen ohne `type="button"` blieb grün.** jsdom löst beim Klick auf einen Button kein
  `submit` aus. Der Test prüft jetzt die Ursache direkt: `attributes('type')` ist `'button'`.
- **Erfolgsmeldung trotz Fehler blieb grün.** Die Sabotage (`isSaved` vor dem Request auf `true`)
  wurde vom `v-else-if` im Template abgefangen — die Absicherung sitzt doppelt. Erst mit `v-if`
  statt `v-else-if` zusätzlich wurde der Test rot.

### Projektdetails (`feature/project-details`, MVP-Schritt 2)

Spielsystem und Beschreibung am Projekt — beide gelten für alle Mitglieder gleich und gehören
deshalb an `project`, nicht an die Membership (anders als später „angepinnt“, das pro Benutzer
gilt).

**Zwei neue Endpunkte**, neben den fünf aus „Projekte“:

| Methode | Pfad | Body | Erfolg | Wer darf |
|---|---|---|---|---|
| `PATCH` | `/api/projects/{projectId}/game-system` | `{ "gameSystem": … }` | 200 mit `ProjectResponseDTO` | nur `GAME_MASTER` |
| `PATCH` | `/api/projects/{projectId}/description` | `{ "description": … }` | 200 mit `ProjectResponseDTO` | nur `GAME_MASTER` |

`POST /api/projects` nimmt zusätzlich `gameSystem` und `description` an; alle Antworten liefern
beide Felder mit.

#### Datenmodell

- **Freier Text statt fester Auswahl** für das Spielsystem. Eine Liste wäre nie vollständig, und
  Editionen und Hausregeln („D&D 5e, 2014 rules“) lassen sich nicht vorab aufzählen.
- **Beschreibung als `TEXT`, die Grenze von 2000 Zeichen im DTO.** 255 Zeichen sind zwei, drei
  Sätze; eine Kampagnenbeschreibung hat Absätze für Setting, Einstieg, Ton, Termine und
  Hausregeln. 2000 Zeichen sind rund 350 Wörter, eine halbe A4-Seite. Die Grenze im DTO statt in
  der Spalte, wie bei `resource.content`: Sie lässt sich ändern, ohne zu migrieren.
- **`columnDefinition = "TEXT"`** an der Entity, weil Hibernate für einen `String` sonst
  `VARCHAR(255)` erwartet und `ddl-auto=validate` beim Start meckern kann.

#### Backend

- **Ein Endpunkt je Feld**, nach der Konvention für feldbezogene Unterpfade wie
  `/api/users/me/username`: jede Änderung mit eigener, vollständiger Validierung, und im Log steht,
  *was* geändert wurde.
- **„update“, nicht „rename“.** Ein Spielsystem benennt man nicht um. Die erste Fassung hieß
  `renameGameSystem`, `GameSystemRenameRequestDTO` und `/gameSystem` (camelCase im Pfad);
  korrigiert zu `updateGameSystem`, `ProjectGameSystemUpdateRequestDTO` und `/game-system`.
- **Leer gespeichert heißt entfernt.** Ein `PATCH` mit `""` oder Leerraum setzt das Feld auf
  `null` — es gibt keinen eigenen „Löschen“-Endpunkt, und keinen braucht es.
- **Normalisiert wird beim Anlegen *und* beim Ändern.** Die erste Fassung von `updateGameSystem`
  rief `blankToNull` nicht auf und hätte Leerraum gespeichert — dasselbe Feld hätte je nach Weg
  zwei Arten von „leer“ gehabt. Jetzt hat jeder Weg einen Test dafür.
- **`StringUtil.blankToNull` in `common`**, herausgezogen aus `MembershipService.normalizeNickName`,
  als die Regel ein zweites Package brauchte. Gleiches Muster wie `SecureTokenUtil`: `final`,
  privater Konstruktor, keine Bean. Weil statisch, wird er in Tests nicht gemockt — der
  `MembershipServiceTest` blieb beim Umbau unverändert grün, und genau das war die Probe.
- **`ProjectSummary.of(Project project, MembershipRole membershipRole)`** baut den Summary an allen
  vier Stellen im Service. Nicht `of(Project)`: Ein Projekt kennt keine Rolle, die Methode müsste
  sie wieder fest einbauen — der Fehler, den die erste Fassung von `getProject` hatte. Erwogen war
  `of(Project, Membership)`; die Rolle allein hält den Summary unabhängig von der Membership-Entity
  und macht das Anlegen einfacher. Der Vorteil „die gespeicherte statt der angenommenen Rolle“ wäre
  hier nur theoretisch, weil `createMembership` die Rolle nicht verändert.
- **`ProjectResponseDTO.from(ProjectSummary)`** — der offene Punkt aus „Projekte“ ist damit
  erledigt. Die erste Fassung nahm ein `Project` und setzte `GAME_MASTER` fest ein; aus demselben
  Grund wie oben falsch, und außerdem verlässt eine Entity die Service-Schicht nicht.
- **Vier Strings in `createProject(userId, name, gameSystem, description, nickName)`** — der
  bekannte Fehlertyp in größerer Form. Abgesichert durch vier verschiedene Testwerte und je einen
  Test für die Reihenfolge in Service, Controller, Store und Formular.
- *Bewusst so gelassen:* Der Block „Membership finden, Spielleiter prüfen, Projekt laden“ steht in
  vier Methoden. Eine weitere Hilfsmethode müsste neben dem Projekt auch die Rolle zurückgeben
  (internes Record) oder sie fest einbauen; bei drei klar lesbaren Zeilen kein Gewinn.

#### Frontend

- **`gameSystem` und `description` als `string | null`** im Typ — mit `string` allein zeigte eine
  ungeprüfte Anzeige „null“ als Wort.
- **`replaceProject(updated)` im Store**, nicht exportiert: `renameProject`, `updateGameSystem` und
  `updateDescription` bestehen nur noch aus Request und diesem Aufruf; die `-1`-Absicherung steht
  einmal statt dreimal.
- **Ein zweiter Rumpf `FormTextArea`** neben `FormField`, für die mehrzeilige Beschreibung. Erwogen
  war ein Prop `multiline` an `FormField` — Label, Klassen und `aria`-Verdrahtung blieben an einer
  Stelle, dafür bekäme der Rumpf eine Verzweigung. Entschieden für den eigenen Rumpf. *Preis:* Die
  Gestaltung steht doppelt; ein Kommentar in beiden Dateien sagt, dass sie zusammen geändert
  werden. Ein `<component :is>` hätte nicht funktioniert: `v-model` an einer dynamischen Komponente
  behandelt Vue wie an einer Vue-Komponente, nicht wie an einem nativen Feld.
- **Anzeige:** Spielsystem auf der `ProjectCard` und im Kopf der `ProjectView`, die Beschreibung
  darunter. Beide unter `v-if`, damit ohne Wert keine leere Zeile Platz nimmt. Die Beschreibung mit
  **`whitespace-pre-line`**, sonst fasst HTML die Absätze zu einem Block zusammen.
- **Bearbeiten in zwei neuen Abschnitten** (`UpdateGameSystemSection`,
  `UpdateDescriptionSection`) zwischen Umbenennen und Löschen; das Löschen bleibt unten.
- **Vorbefüllung mit `ref(props.project.gameSystem ?? '')`.** Das Feld erwartet über `defineModel`
  einen `string`. Ohne `?? ''` zeigt Vue `null` genauso als leeres Feld an — im Browser und in jsdom
  ist kein Unterschied zu sehen. **Die Absicherung ist der `type-check`**, nicht der Komponententest:
  Die Gegenprobe (das `?? ''` entfernen) ließ den Test grün und nur `vue-tsc` rot werden.

#### Was die Tests absichern

- **Backend:** `StringUtilTest` (4: `null`, `""`, Leerraum mit Tabulator, Wert mit Leerzeichen
  bleibt); im `ProjectServiceTest` je ein Test für Reihenfolge und Normalisierung beim Anlegen und
  je vier für `updateGameSystem` und `updateDescription` (Erfolg, leer wird `null`, 404, 403); im
  `ProjectControllerTest` je vier für die zwei Endpunkte (200, 404, 403, 401). Kein Test für die
  2000 Zeichen — `@Size(max)`-Grenzen werden nach Konvention nicht getestet.
- **Erwartete Werte mit dem Konstruktor, nicht mit `ProjectSummary.of`.** Nähme der Test dieselbe
  Fabrik wie der Produktionscode, wären sich beide auch bei vertauschten Feldern einig.
- **`VALID_REQUEST` im Controller-Test muss jedes Feld enthalten, das der Stub erwartet.** Fehlten
  `gameSystem` und `description`, kämen sie als `null` an, der Stub passte nicht, Mockito gäbe `null`
  zurück — und der Test scheiterte mit einer 500 an einer Stelle, die mit der Aussage nichts zu tun
  hat.
- **Frontend:** im Store je ein Test für Pfad und Body der zwei Update-Actions (ein `{ description }`
  an `/game-system` würde das Backend still ignorieren); je zwei für die zwei neuen Abschnitte
  (leer bei `null`, ID und Wert an die *richtige* Action, Fehler ohne Bestätigung). Die Reihenfolge
  der vier Argumente prüfen die angepassten Tests für Store und `CreateProjectForm`; dass
  `FormTextArea` `v-model` durchreicht, belegt der Formulartest nebenbei.

### Integrationstests für Projekte (`chore/project-integration-tests`)

Vier Klassen, sieben neue Tests. Was Unit- und Controller-Tests mit Mocks nicht zeigen können:
echte Fremdschlüssel, echte Kaskaden, zwei echte Benutzer.

**Was die vier Klassen belegen:**

- **`ProjectFlowIT`** — die ganze Strecke eines Spielleiters: anlegen (201, alle Felder), in der
  Übersicht finden, umbenennen, Spielsystem und Beschreibung ändern, frisch abrufen, löschen
  (204), danach 404 und leere Übersicht. Die Beschreibung trägt einen Absatz (`\n\n`), damit
  belegt ist, dass `TEXT` die Umbrüche hält. Ein zweiter Test legt mit reinem Leerraum an und
  liest per SQL nach: In der Datenbank steht `null`, nicht `"   "`.
- **`ProjectAccessIT`** — fremd und unbekannt geben 404 mit gleichem Body. Ein Fremder bekommt
  auch beim Umbenennen 404, nicht 403: erst Mitglied, dann Rolle, jetzt im echten Stack belegt.
  Ein Spieler sieht das Projekt mit Rolle `PLAYER` und kann es abrufen, bekommt beim Umbenennen
  und Löschen 403 — und danach steht der alte Name nachweislich in der Datenbank.
- **`ProjectDeletionIT`** — Projekt löschen räumt beide Memberships ab, die Benutzer bleiben.
  Die Kaskade läuft vom Projekt zur Membership, nie weiter.
- **`AccountDeletionIT`**, um zwei Tests erweitert — Spielleiter löscht sein Konto: Projekt und
  alle Memberships weg, der Spieler bleibt. Spieler löscht sein Konto: nur seine Membership
  verschwindet, das Projekt funktioniert für den Spielleiter weiter. Das ist der Fall, der vor V9
  mit einer 500 scheiterte.

**Fund: Der `TRUNCATE` hat `project` nie geleert.** `TRUNCATE user_account CASCADE` erreicht nur
Tabellen mit Fremdschlüssel *auf* `user_account` — `membership` ja, `project` nicht. Projektzeilen
überlebten deshalb von Test zu Test. Korrektur: `TRUNCATE user_account, project CASCADE`;
`resource` und `permission` hängen an diesen beiden und werden mitgenommen. Die falsche Aussage in
„Integrationstests“ oben ist korrigiert.

**Die Basisklasse wächst, statt dass jede Testklasse dasselbe schreibt.** `registerAndLogin`,
`bearer`, `createProject`, `userIdOf`, die Konstante `TEST_PASSWORD` und das Record
`ProjectResponse` stehen jetzt in `AbstractIntegrationTest`. Hilfsmethoden ändern die
Testkonfiguration nicht und kosten damit keinen zweiten Kontext. `ProblemResponse` bleibt in
`ProjectAccessIT`, weil nur dieser Test ihn braucht. `AuthFlowIT` und der erste Test in
`AccountDeletionIT` registrieren sich weiter selbst — bewusst nicht umgebaut.

**„Gleicher Body“ heißt: ohne `instance`.** Spring trägt in jede `ProblemDetail`-Antwort den
aufgerufenen Pfad ein. Der unterscheidet sich zwangsläufig (`/api/projects/5` gegen
`/api/projects/1005`), verrät aber nichts — er wiederholt nur, was der Client geschickt hat.
Verglichen wird ein Record aus `status`, `title` und `detail`.

**Spieler-Memberships per SQL.** Einladen gibt es erst in Schritt 3. Der Test schreibt die Zeile
direkt: Thema sind Zugriff und Kaskade, nicht der Weg, auf dem die Zeile entsteht. Sobald es den
Endpunkt gibt, kann er das ersetzen.

**Vorbedingung vor jeder Löschprüfung.** Jeder Kaskadentest zählt erst die Zeilen, die
verschwinden sollen. Ohne das wäre „danach 0“ auch grün, wenn sie nie angelegt worden wären.

**Nach einem 403 den gespeicherten Zustand prüfen.** Der Status allein zeigt nicht, ob trotzdem
gespeichert wurde — und ein 403 mit Nebenwirkung wäre der schlimmste Fall. Deshalb liest
`ProjectAccessIT` den Namen danach per SQL nach.

**`PATCH` und `DELETE` über `exchange`** mit der HTTP-Methode als Argument, damit jeder Aufruf
ein `ResponseEntity` mit Status liefert.

**PowerShell:** eine einzelne Klasse mit `./mvnw verify "-Dit.test=ProjectAccessIT"` — die
Anführungszeichen wie in „CI“ beschrieben.

**Bewusst nicht in dieser Branch:** die Kaskade auf `resource` und `permission`. Es gibt noch
keinen Endpunkt, und die Spalten für SQL-Inserts müssten geraten werden. Kommt mit dem
Resource-Feature (siehe „Vertagte Tests“).

---

### Mitglieder und Einladungslink (`feature/membership-backend`, MVP-Schritt 3)

Zehn Endpunkte, gebaut in der Reihenfolge der Tabelle. Jeder Endpunkt bekam seinen eigenen
Commit samt Postman-Prüfung, die Tests folgten paarweise in eigenen Commits.

| Methode | Pfad | Erfolg | Wer darf |
|---|---|---|---|
| `GET` | `/api/projects/{projectId}/memberships` | 200, Liste mit `id`, `userName`, `nickName`, `membershipRole`, `isCurrentUser` | jedes Mitglied |
| `POST` | `/api/projects/{projectId}/invite-link` | 201 mit `token` und `expiresAt`, ersetzt den alten Link | Spielleiter |
| `GET` | `/api/projects/{projectId}/invite-link` | 200, beide Felder `null` ohne gültigen Link | Spielleiter |
| `DELETE` | `/api/projects/{projectId}/invite-link` | 204, auch ohne Link | Spielleiter |
| `GET` | `/api/invite-links/{token}` | 200, Vorschau mit `projectId`, `projectName`, `gameSystem`, `isMember` | jeder Angemeldete |
| `POST` | `/api/invite-links/{token}/memberships` | 201 mit `ProjectResponseDTO` als `PLAYER`; schon Mitglied: 200 mit der bestehenden Rolle | jeder Angemeldete |
| `DELETE` | `/api/projects/{projectId}/memberships/{membershipId}` | 204 | Spielleiter, Ziel nicht der Spielleiter |
| `DELETE` | `/api/projects/{projectId}/memberships/me` | 204 | nur Spieler |
| `PATCH` | `/api/projects/{projectId}/memberships/{membershipId}/nickname` | 200 mit dem Eintrag | Spielleiter, jedes Ziel |
| `PATCH` | `/api/projects/{projectId}/memberships/me/nickname` | 200 mit dem Eintrag | jedes Mitglied |

**Fehlerfälle, alle mit festem Titel und ohne `detail`:**

| Fall | Status | Titel |
|---|---|---|
| Nicht Mitglied oder Projekt unbekannt | 404 | `Project not found` |
| Mitglied ohne Spielleiter-Rolle | 403 | `Access denied` |
| Ziel-Membership fehlt oder gehört zu einem anderen Projekt | 404 | `Membership not found` |
| Spielleiter soll entfernt werden oder will gehen | 409 | `Game master membership cannot be removed` |
| Link unbekannt oder abgeschaltet | 404 | `Invite link not valid` |
| Link abgelaufen | 410 | `Invite link expired` |
| Nickname länger als 255 Zeichen | 400 | Feldfehler unter `errors.nickName` |
| Ohne Token | 401 | – |

#### Abweichungen vom Plan

- **409 statt 403, wenn der Spielleiter sich entfernen oder das Projekt verlassen will.** 403
  hieße „dir fehlt die Rolle“, er ist aber Spielleiter. Die Anfrage kollidiert mit dem Zustand:
  Ein Projekt braucht seinen Spielleiter. Ohne diese Prüfung hätte sich der Spielleiter über seine
  eigene Membership-ID selbst entfernen können — das Projekt wäre danach von niemandem mehr zu
  verwalten oder zu löschen gewesen. Die Prüfung heißt `requireNotGameMaster` und wird von beiden
  Endpunkten genutzt.
- **Die Vorschau zeigt keinen Spielleiter-Namen.** Dafür hätte es eine öffentliche Methode
  gebraucht, die zu einer Projekt-ID Benutzerdaten liefert, ohne den Aufrufer zu prüfen (der Token
  ist hier der Zugang, nicht die Membership). Das widerspricht der IDOR-Regel unten. Projektname
  und Spielsystem genügen, um zu erkennen, wohin der Link führt.
- **Packages entschieden:** Der Link liegt in `project.invite`, die Mitglieder in `membership`.
  Der Link hängt an der Tabelle `project` und gehört fachlich zum Projekt; ein Unterpackage hält
  `project` trotzdem übersichtlich.

#### Refactor: Zugriffsprüfung im `MembershipService`

Bis Schritt 2 lagen `findMembershipOrThrow` (404) und `requireGameMaster` (403) privat im
`ProjectService`. In Schritt 3 brauchen sie auch `MembershipService` und `InviteLinkService`. Der
`MembershipService` kann den `ProjectService` nicht aufrufen: `project` hängt schon von
`membership` ab, die Gegenrichtung wäre ein Kreis. Deshalb liegen beide Prüfungen jetzt öffentlich
im `MembershipService`, und `ProjectNotFoundException` und `ProjectAccessDeniedException` sind nach
`common` gewandert. Abhängigkeitsrichtung: `project` → `membership` → `common`.

Öffentlich ist hier unbedenklich: `findMembershipOrThrow(userId, projectId)` liefert nur die
Membership des Aufrufers selbst. Der `ProjectServiceTest` stubbt die beiden Prüfungen seitdem
(`when(…findMembershipOrThrow…)`, `doThrow(…).when(…).requireGameMaster(…)`), statt das
Repository dahinter zu kennen.

#### IDOR: keine ungeschützten öffentlichen Methoden

- **Keine öffentliche Methode liefert Daten per ID, ohne den Aufrufer zu prüfen.** Ein
  `getMembershipsByProjectId` gab es kurz und wurde wieder entfernt — jeder andere Service hätte
  darüber die Mitglieder eines beliebigen Projekts lesen können. An seine Stelle trat
  `getMembershipsForProject(userId, projectId)` mit der Prüfung darin.
- **`findProjectOrThrow` steht bewusst zweimal da**, privat im `ProjectService` und im
  `InviteLinkService`. Eine öffentliche Fassung wäre genau so eine ungeprüfte Methode. Sicherheit
  geht vor Doppelung vermeiden.
- **Das Ziel wird über `findByIdAndProjectId` gesucht**, nicht über `findById`. Die
  Membership-ID allein reicht nicht: Ein Spielleiter aus Projekt A könnte sonst über die URL von
  Projekt A eine Membership aus Projekt B entfernen oder umbenennen. Gehört die ID zu einem
  anderen Projekt, gibt es 404 `Membership not found`.
- **Fehlt der Aufrufer, ist das Projekt nicht gefunden; fehlt das Ziel, die Membership.** Aus
  Sicht des Aufrufers existiert ein Projekt, in dem er nicht Mitglied ist, nicht. Die
  `MembershipNotFoundException` kann nur bekommen, wer die Zugriffsprüfung schon bestanden hat.

#### Der Einladungslink — Flyway V11

```sql
ALTER TABLE project
    ADD COLUMN invite_token VARCHAR(43),
    ADD COLUMN invite_token_expires_at TIMESTAMP WITH TIME ZONE,
    ADD CONSTRAINT uq_project_invite_token UNIQUE (invite_token),
    ADD CONSTRAINT ck_project_invite_link CHECK
    ((invite_token IS NOT NULL) = (invite_token_expires_at IS NOT NULL));
```

- **43 Zeichen** ist genau die Länge von `SecureTokenUtil.createRawToken()` (Base64URL ohne
  Padding). Der CHECK vergleicht zwei Wahrheitswerte: beide gesetzt oder beide leer.
- **Die Entity ändert den Link nur über sprechende Methoden:** `renewInviteToken(token,
  expiresAt)`, `clearInviteToken()` und `hasActiveInviteToken(now)`. Die Zeit kommt als Parameter
  herein, damit der Test mit festen Zeitpunkten arbeitet statt mit `Instant.now()`.
- **Laufzeit über `InviteLinkProperties`**, Standard `Duration.ofDays(7)` direkt am Feld, in
  `application.properties` als `handout-manager.invite-link.ttl=7d`. Ohne `@Validated`, weil es
  keine Bedingung zu prüfen gibt: Ein fehlender Wert fällt auf den Standard zurück.
- **`GET` räumt einen abgelaufenen Link nicht weg.** Er liefert `token` und `expiresAt` als `null`,
  die Spalten bleiben stehen, bis der Spielleiter erneuert oder abschaltet. Ein `GET` hat keine
  Nebenwirkung, und nur weil der Token noch da ist, kann der Beitritt 410 von 404 unterscheiden.
- **Vorschau und Beitritt prüfen den Token über dieselbe private Methode**
  (`findProjectByActiveInviteTokenOrThrow`): unbekannt oder abgeschaltet → 404, abgelaufen → 410.
  Die Unterscheidung verrät nichts, weil Tokens zufällig sind.
- **Geloggt werden nur IDs**, erst nach dem `save`. Nie der Token — er ist im Klartext gespeichert,
  das Log soll ihn nicht ein zweites Mal enthalten. Nie der Nickname — freier Text im Log ist eine
  Einfallstür für gefälschte Log-Zeilen (*Log Injection*).

#### Vorschau und Beitritt

- **Die Vorschau prüft keine Membership.** Der Token ist der Zugang; wer ihn hat, darf sehen,
  wohin er führt. `isMember` sagt dem Frontend, ob es gleich ins Projekt weiterleiten kann.
- **Schon Mitglied: 200 mit der bestehenden Rolle**, auch für den Spielleiter, der seinen eigenen
  Link testet. Kein Fehler, keine zweite Zeile, keine Log-Zeile. Neu: 201 als `PLAYER`. Der Service
  gibt dafür `InviteLinkJoinResult(project, isNewMembership)` zurück, der Controller wählt daraus
  den Status.
- **Bekannte Einschränkung: Doppelklick beim Beitreten.** Zwei gleichzeitige Anfragen finden beide
  keine Membership, die zweite scheitert am UNIQUE auf `(user_id, project_id)` mit einer 500. Es
  entsteht nichts Doppeltes, nur der Statuscode ist falsch. Akzeptiert; das Frontend soll den
  Button während der Anfrage sperren.

#### Mitgliederliste

- **Zwei Abfragen, egal wie viele Mitglieder:** `findByProjectId`, dann die Benutzer mit **einem**
  `findAllById` und Zuordnung über eine Map. Damit ist der N+1-Punkt aus Schritt 2 erledigt.
- **Sortiert wird im Backend nach derselben Regel, nach der das Frontend anzeigt:** Spielleiter
  zuerst, dann nach Anzeigename — Nickname, ohne Nickname der Benutzername. Nach dem Benutzernamen
  zu sortieren, aber den Nickname anzuzeigen, sähe in der Oberfläche unsortiert aus.
- **Spielleiter zuerst über `!= GAME_MASTER`**, nicht über die Reihenfolge im Enum. Eine später
  ergänzte Rolle verschiebt sonst stillschweigend die Sortierung.
- **`Collator.getInstance(Locale.GERMAN)`** statt `String.compareTo`: Umlaute stehen bei ihrem
  Grundbuchstaben („Ärni“ vor „Bert“, nicht hinter „Zora“), Groß- und Kleinschreibung spielt keine
  Rolle.

#### Entfernen, Verlassen, Nickname

- **Entfernen:** Aufrufer ist Mitglied (404), ist Spielleiter (403), Ziel liegt im Projekt (404),
  Ziel ist nicht der Spielleiter (409), dann `delete`.
- **Verlassen:** Mitglied (404), nicht der Spielleiter (409), dann `delete`. Wiederbeitritt über
  einen gültigen Link bleibt möglich.
- **Nickname:** Der Spielleiter ändert jeden, auch sich selbst; jedes Mitglied ändert den eigenen.
  „Leer wird `null`“ läuft beim Anlegen und beim Ändern über `StringUtil.blankToNull` — sonst
  gälte beim Ändern eine andere Regel als beim Anlegen.
- **Beide Nickname-Endpunkte geben 200 mit dem Eintrag zurück**, nicht 204. Erwogen war 204, weil
  das Frontend den neuen Nickname ohnehin kennt. Entschieden für die Konsistenz: `PATCH …/name`
  gibt die geänderte Ressource zurück, also tun es alle `PATCH`-Endpunkte. Der Service lädt dafür
  den Benutzer zur Membership. Fehlt er, wirft `findUserByIdOrThrow` die bestehende
  `UserNotFoundException` (404 „Not found“) — ein Datenfehler, den der Fremdschlüssel praktisch
  verhindert.
- **`isCurrentUser`** kommt über `userId.equals(membership.getUserId())` zustande, nie fest
  eingetragen. Bei `/me` ist es immer `true`; beim Spielleiter-Endpunkt `true`, wenn er seinen
  eigenen Eintrag ändert. `equals` statt `==`, weil `Long` ein Objekt ist und `==` jenseits von 127
  Referenzen vergleicht.

#### Was die Tests absichern

- **`MembershipServiceTest`** (31, davon 27 neu): Zugriffsprüfung (404, 403); Liste mit
  Spielleiter zuerst und Sortierung nach Anzeigename samt Umlaut; Entfernen und Verlassen je mit
  Erfolg, 404, 403 und 409, bei jedem Fehler ohne `delete` — und bei 404 und 403 wird das Ziel gar
  nicht erst gesucht; beide Nickname-Wege mit gespeichertem Wert, Leerraum als `null` und
  `isCurrentUser`.
- **`InviteLinkServiceTest`** (26): Erzeugen, Abrufen, Abschalten, Vorschau, Beitritt — jeweils
  mit Erfolg und allen Fehlerfällen; die Laufzeit kommt aus den Properties; ein abgelaufener Link
  liefert beim Abrufen `null`, bei Vorschau und Beitritt 410; ein bestehendes Mitglied behält seine
  Rolle, und es wird keine zweite Membership angelegt.
- **`ProjectTest`** (5): `hasActiveInviteToken` mit festen Zeitpunkten.
- **`InviteLinkControllerTest`** (23) und **`MembershipControllerTest`** (23): Statuscodes je
  Endpunkt, Felder auf dem Draht, 404/403/409/410 mit festem Titel, 400 mit Meldungstext, 400 und
  401 erreichen den Service nicht; `/me` landet beim richtigen Endpunkt und nicht bei
  `{membershipId}`.

**Testwerte, die einen falschen Code sichtbar machen.** Der Spielleiter heißt „Zora“ und steht
alphabetisch zuletzt — steht er trotzdem vorn, sortiert der Code nach Rolle. Ein Spieler trägt einen
Nickname, der anders sortiert als sein Benutzername. „Ärni“ prüft den `Collator`. `USER_ID`,
`PROJECT_ID` und `MEMBERSHIP_ID` sind 1, 2 und 3: Drei `Long` hintereinander lassen sich vertauschen,
ohne dass der Compiler es merkt, und bei gleichen Werten bliebe das unentdeckt. Ein Nickname-Test
mit Zoras eigener Membership belegt `isCurrentUser: true` — ein fest eingetragenes `false` stand in
der ersten Fassung tatsächlich im Code.

**Postman:** Ordner „Memberships“ und „Invite links“. Ein Post-response-Skript am
`POST …/invite-link` setzt `{{inviteToken}}`, eines am `GET …/memberships` setzt `{{membershipId}}`
auf den ersten Spieler, der nicht man selbst ist. Ein Pre-request-Skript erzeugt
`{{longNickName}}` mit 256 Zeichen für den 400-Fall.

---

## 9. Offene Punkte / nächste Schritte

- ~~**FK-Löschverhalten**~~ — *erledigt mit V9* (Abschnitt 8, „Projekte“). Offen bleibt nur
  `resource.created_by`, siehe „Vertagte Entscheidungen aus MVP-Schritt 2“.
- **Datei-Speicherung:** `file_path` hält nur einen Verweis. Wo landen hochgeladene Dateien physisch (lokales Filesystem, Volume, Object Storage)? Noch offen.
- **Namenskonventionen:** siehe `naming-conventions.md`.

### Branch-Plan für MVP-Schritt 1 (Auth)

Aufgeteilt, damit kein Branch zu groß wird. Reihenfolge ergibt sich aus den Abhängigkeiten:

1. **`feature/auth-backend`** *(abgeschlossen, gemergt)* — jjwt, `JwtProperties`, `JwtService`
   + Tests, minimale `SecurityConfig`, `refresh_token` (V6, Entity, Repository).
2. **`feature/user`** *(abgeschlossen, gemergt)* — `UserService`, Passwort-Hashing,
   E-Mail-Normalisierung und -Eindeutigkeit, `EmailAlreadyExistsException`. **Zuerst**, weil
   Registrierung einen Benutzer schreibt und Login einen liest.
3. **`feature/auth`** *(abgeschlossen, gemergt)* — Endpunkte, Refresh-Mechanik mit Rotation,
   **JWT-Filter**, `GlobalExceptionHandler`, Cookie-/CORS-Konfiguration,
   `AuthenticationEntryPoint`. Der Filter gehört bewusst hierher und nicht in Branch 1: Er
   braucht ein echt ausgestelltes Token und einen geschützten Endpunkt, um überhaupt prüfbar zu
   sein — und er fasst `SecurityConfig` an, dieselbe Datei wie die Endpunkt-Regeln.
4. **`feature/auth-frontend`** *(abgeschlossen, gemergt)* — Vue-Projekt, Tailwind, Auth-Store,
   Login- und Registrierungsformular, Router mit Guard, Start-Reihenfolge in `main.ts`, Request-
   und Response-Interceptor, Vitest-Test für die Refresh-Sperre.
5. **`chore/github-actions`** *(abgeschlossen, gemergt)* — CI vor den nächsten Features, damit
   alle folgenden Branches geprüft ankommen.
6. **`feature/user-management`** *(abgeschlossen, gemergt)* — Profil lesen, Benutzername und
   Passwort ändern, Konto löschen; `revoked_reason` (V7), `RefreshCookieFactory`,
   Einstellungsseite mit drei Komponenten, `userStore`, Tests auf beiden Seiten.
7. **`feature/password-reset`** *(abgeschlossen)* — `password_reset_token` (V8),
   `PasswordResetService`, zwei Endpunkte, `email`-Package mit `EmailSender`, Herausziehen von
   `SecureTokenUtil`, zwei Frontend-Komponenten, Tests auf beiden Seiten.

**Tests** laufen im jeweiligen Branch mit, nicht in einem eigenen: Test und zugehöriger Code
sind dasselbe Stück Arbeit. Die Historie trennt das über den Commit-Typ `test`.

**Merkposten zur Reihenfolge:** Was nicht zum Feature gehört (Ignore-Regeln, Testumbenennungen
aus bereits gemergten Bereichen), gehört direkt auf `main` — sonst erbt ein später abzweigender
Branch die Änderung nicht.

### Nächste Branches

*Erledigt: `refactor/async-mail`, `refactor/form-fields`, `chore/integration-tests`,
`chore/validation-tests`, `feature/project-backend`, `feature/project-frontend`,
`feature/project-details` und `chore/project-integration-tests` — Entscheidungen und Nachweise in
Abschnitt 8.*

*`feature/project-details` kam bewusst **vor** die Integrationstests, weil die neuen Felder genau
die Endpunkte ändern, die diese prüfen sollen. Der Preis: Der Nachweis, dass V9 beim Kontolöschen
wirklich kaskadiert, wartete einen Branch länger — erbracht in `chore/project-integration-tests`.*

Branches für MVP-Schritt 3, in dieser Reihenfolge:

1. **`chore/local-seed-data`** — Testpersonas für die lokale Entwicklung (Details unten).
2. **`feature/membership-backend`** *(abgeschlossen)* — Migration V11 und die zehn Endpunkte.
   Entscheidungen und Nachweise in Abschnitt 8, „Mitglieder und Einladungslink“.
3. **`feature/membership-frontend`** — Einstellungsabschnitt für den Link, Beitrittsseite,
   Mitgliederliste, Weiterleitung nach dem Login.
4. **`chore/membership-integration-tests`** — Integrationstests für Schritt 3.

„membership“ statt „invite“ im Namen, weil alles in Schritt 3 die Membership betrifft: Beitreten
legt eine an, Entfernen und Verlassen löschen sie, der Nickname liegt an ihr.

*Anpinnen und Startseite* kamen ursprünglich von Schritt 2 nach Schritt 3 und sind jetzt ans Ende
gewandert (Schritt 6 oder 7): Schritt 3 war mit dem Einladungslink schon so groß wie die bisherigen
Projekt-Branches zusammen, und Anpinnen lohnt erst, wenn es durch Beitritte mehrere Projekte pro
Person gibt.

### MVP-Schritt 3 (geplant)

**Umfang:**

1. **Einladungslink** — erzeugen bzw. erneuern, abschalten, Vorschau für den Eingeladenen,
   beitreten.
2. **Weiterleitung nach Login und Registrierung** zurück zum Link.
3. **Mitgliederliste** im Projekt.
4. **Mitglied entfernen** (Spielleiter) — Pflicht, sobald jeder mit Link beitreten kann.
5. **Projekt verlassen** (Spieler) — wer selbst beitreten kann, soll auch selbst gehen können.
6. **Nickname ändern** — Spielleiter alle, jeder seinen eigenen.

#### Einladungsweg: Link statt E-Mail-Suche

Ursprünglich gedacht war: Spielleiter sucht einen Spieler per E-Mail, schickt eine Einladung, der
Spieler nimmt an oder lehnt ab. **Verworfen wegen der Suche:** Zeigt sie ein Ergebnis („Ben
gefunden“ gegen „kein Benutzer“), kann jeder angemeldete Benutzer ein Projekt anlegen und
durchprobieren, welche Adressen registriert sind — dieselbe Benutzer-Enumeration, die Login,
Registrierung und Passwort-Reset ausdrücklich verhindern. Discord verrät beim Hinzufügen zwar, ob
ein Name existiert, sucht aber über **öffentliche** Benutzernamen, nicht über private E-Mails.

Verglichen wurden drei Wege: sichtbare Suche, E-Mail-Einladung in einem Schritt mit immer gleicher
Antwort, Einladungslink. **Entschieden für den Link**, wie D&D Beyond und Discord-Server: keine
Suche, also keine Enumeration; der Spielleiter teilt ihn über den Kanal, den die Gruppe ohnehin
nutzt; rund halber Aufwand der E-Mail-Einladung. Annehmen heißt „Beitreten“, Ablehnen heißt den
Link nicht nutzen. Die E-Mail-Einladung ist als eigener späterer Schritt vertagt.

#### Der Link

- **Ein Link pro Projekt**, als zwei Spalten an `project` (Migration V11): `invite_token` und
  `invite_token_expires_at`, beide nullable, UNIQUE auf dem Token, ein CHECK, dass beide nur
  gemeinsam gesetzt oder leer sind (Muster wie `ck_refresh_token_revoked`). Eine eigene Tabelle
  bräuchte es erst für mehrere Links gleichzeitig oder Nutzungsgrenzen.
- **Erzeugt mit `SecureTokenUtil`**, wie Refresh- und Reset-Token.
- **Im Klartext gespeichert — bewusste Ausnahme** von der Regel „Tokens nur als Hash“. Gehasht
  könnte der Spielleiter den Link nur direkt nach dem Erzeugen sehen; verlegt er ihn, müsste er
  einen neuen erzeugen und den schon verteilten entwerten. Vertretbar wegen der Schadenshöhe:
  Ein geleakter Refresh-Token heißt fremde Sitzung, ein Reset-Token fremdes Konto, ein
  Einladungslink nur „Beitritt als Spieler“. Durch die Whitelist sieht ein neuer Spieler fast
  nichts (Projektname, Beschreibung, Mitglieder, keine Inhalte), der Spielleiter sieht jeden
  Beitritt und kann entfernen oder erneuern, und wer die Datenbank lesen kann, hat ohnehin alles.
- **Token im URL-Pfad** — ebenfalls eine bewusste Ausnahme von „Geheimnisse nie in die URL“: Ein
  Einladungslink ist dafür gemacht, als URL in Chats zu landen. Gehört zur selben Ausnahme.
- **Feste Laufzeit von 7 Tagen**, konfigurierbar über `handout-manager.invite-link.ttl` (Muster
  wie die Reset-Laufzeit). Ein alter Link im Gruppenchat stirbt von selbst. Erneuern erzeugt ein
  neues Token und setzt die Laufzeit zurück. Die Einstellungen zeigen, bis wann der Link gilt.
- **Das Backend liefert nur das Token**, nicht die URL. Das Frontend baut `/join/{token}` mit
  seiner eigenen Adresse — das Backend muss die Frontend-Adresse nicht kennen.
- **Der Link legt immer `PLAYER` an.** Damit ist „mehrere `GAME_MASTER`“ für Schritt 3 entschieden:
  Es bleibt bei einem.

#### Beitritt

- **Beitrittsseite `/join/:token`** zeigt Projektname und Spielsystem, dazu „Beitreten“ und „Abbrechen“. Abbrechen speichert nichts. *Umgesetzt ohne den Namen des
  Spielleiters* (Abschnitt 8, „Abweichungen vom Plan“).
- **Optionaler Nickname beim Beitreten**, leer wird `null`.
- **Wer schon Mitglied ist**, wird ohne Fehlermeldung ins Projekt geleitet — auch der Spielleiter,
  der seinen eigenen Link testet.
- **Nicht angemeldet:** weiter auf `/login`, danach zurück zur Beitrittsseite; ohne Konto über die
  Registrierung und ebenfalls zurück. Der Router-Guard muss sich das Ziel merken — das gibt es
  bisher nicht.
- **Schutz vor Open Redirect:** Das Ziel wird nur übernommen, wenn es ein interner Pfad ist (beginnt
  mit `/`, nicht mit `//`). Sonst ließe sich über einen präparierten Login-Link auf eine fremde
  Seite weiterleiten.
- **Ungültiger oder abgeschalteter Link:** 404, „Dieser Einladungslink ist nicht gültig.“
  **Abgelaufener Link:** **410 Gone** mit eigener Meldung („abgelaufen, frag deinen Spielleiter
  nach einem neuen“). Die Unterscheidung verrät nichts, weil Tokens zufällig sind.

#### Mitglieder

- **Alle Mitglieder sehen die Liste**, nicht nur der Spielleiter — am Tisch kennt man sich auch.
- **Je Eintrag:** Nickname, ohne Nickname der Benutzername, dazu die Rolle. Das Backend liefert
  beides getrennt, das Frontend entscheidet. **Die E-Mail-Adresse nie**, auch nicht für den
  Spielleiter.
- **Reihenfolge:** Spielleiter zuerst, dann Spieler alphabetisch.
- **`isCurrentUser`** je Eintrag zeigt dem Frontend den eigenen, ohne Benutzer-IDs preiszugeben.
- **Entfernen nur durch den Spielleiter, nur Spieler als Ziel.** Sich selbst kann er nicht
  entfernen.
- **Verlassen nur als Spieler.** Der Spielleiter kann nur löschen — sonst bliebe das Projekt ohne
  Besitzer.
- **Wiederbeitritt nach dem Entfernen:** Ein Entfernter könnte mit dem noch gültigen Link
  zurückkommen. Die Oberfläche fragt deshalb nach dem Entfernen: „Einladungslink auch erneuern?“
  Bewusst **nicht automatisch** — sonst wäre der Link auch für Leute tot, die gerade eingeladen
  wurden, ohne dass der Spielleiter es merkt. Keine Sperrliste in Schritt 3.
- **Wiederbeitritt nach dem Verlassen** ist erlaubt, solange der Link gilt.

#### Nickname

- Spielleiter ändert jeden im Projekt, jeder Spieler nur seinen eigenen.
- Leer wird `null` (`StringUtil.blankToNull`), höchstens 255 Zeichen.
- **Keine Eindeutigkeit im Projekt** — zwei „Gandalf“ sind erlaubt; eine Sperre kostet Fehlerfälle
  und Tests, am Tisch klärt man das selbst.
- Bearbeitet wird in der Mitgliederliste.
- **Zwei Endpunkte** (`/me` und `/{membershipId}`), damit jede Regel einfach bleibt.

#### Endpunkte

Wer nicht Mitglied ist, bekommt 404; wer Mitglied ist, aber die Rolle nicht hat, 403. Ohne Token 401.
*Umgesetzt mit Abweichung:* Will der Spielleiter sich entfernen oder das Projekt verlassen, gibt
es 409 statt 403 (Abschnitt 8, „Abweichungen vom Plan“).

| Methode | Pfad | Erfolg | Wer |
|---|---|---|---|
| `GET` | `/api/projects/{projectId}/invite-link` | 200 mit `token` und `expiresAt` (beide `null` ohne gültigen Link) | Spielleiter |
| `POST` | `/api/projects/{projectId}/invite-link` | 201, neuer Link ersetzt den alten | Spielleiter |
| `DELETE` | `/api/projects/{projectId}/invite-link` | 204, auch ohne Link | Spielleiter |
| `GET` | `/api/invite-links/{token}` | 200, Vorschau (Projekt-ID, Name, Spielsystem, `isMember`); 404 ungültig, 410 abgelaufen | jeder Angemeldete |
| `POST` | `/api/invite-links/{token}/memberships` | 201 mit `ProjectResponseDTO` (Rolle `PLAYER`), optionaler `nickName`; schon Mitglied: 200 | jeder Angemeldete |
| `GET` | `/api/projects/{projectId}/memberships` | 200, Liste mit `id`, `userName`, `nickName`, `membershipRole`, `isCurrentUser` | jedes Mitglied |
| `DELETE` | `/api/projects/{projectId}/memberships/{membershipId}` | 204 | Spielleiter, Ziel nur Spieler |
| `DELETE` | `/api/projects/{projectId}/memberships/me` | 204 (verlassen) | nur Spieler |
| `PATCH` | `/api/projects/{projectId}/memberships/{membershipId}/nickname` | 200 mit dem Eintrag | Spielleiter |
| `PATCH` | `/api/projects/{projectId}/memberships/me/nickname` | 200 mit dem Eintrag | jedes Mitglied |

**Reihenfolge im Backend-Branch:** Migration V11, dann die Liste (`GET …/memberships`) zuerst —
am einfachsten, und mit ihr ist jeder spätere Schritt in Postman sofort prüfbar —, dann Link
erzeugen, abrufen, abschalten, Vorschau, Beitritt, Entfernen, Verlassen, Nickname per ID, eigener
Nickname. *Entschieden:* Der Link liegt in `project.invite`, die Mitglieder in `membership`.

#### Testpersonas (`chore/local-seed-data`)

- **PowerShell-Skript `scripts/seed-local.ps1`** im Repo-Root. Leert zuerst per
  `docker compose exec` mit `TRUNCATE user_account, project RESTART IDENTITY CASCADE` (über die API
  nicht möglich — die Passwörter alter Testkonten sind unbekannt), registriert dann über die
  **echte API** (echte Validierung, echtes Hashing), loggt die Spielleiter ein und legt ihre
  Projekte an. Basis-URL fest `http://localhost:8080`, Abbruch beim ersten Fehler, Abbruch mit
  klarer Meldung, wenn das Backend nicht läuft. Personas und Projekte als Liste oben im Skript.
- **Verworfen:** eine Flyway-Migration (liefe auch in Produktion), ein Spring-Seeder (Testcode im
  Produktions-Jar), ein SQL-Skript (BCrypt-Hash von Hand, an der Anwendung vorbei).
- **12 Personas, 6 Projekte**, alle mit Passwort `pass1234`, Adressen unter `example.com`
  (reserviert für genau solche Zwecke): `gm.anna` (3 Projekte, darunter eines mit mehrzeiliger
  Beschreibung und eines ohne), `gm.bernd` (2), `gm.clara` (1, ohne Spielsystem und Beschreibung),
  dazu neun Spieler `player.<name>` ohne Projekte. Einige Spielleiter mit Nickname, einige ohne.
- **Doku `docs/test-personas.md`** mit Tabelle, Besonderheiten der Projekte, Skriptaufruf und dem
  Hinweis „nur lokal“.
- ~~**Nachtrag nach dem Backend-Branch**~~ — *erledigt in `chore/seed-invite-memberships`:* Das
  Skript erzeugt für jedes Projekt mit Beitritten einen echten Einladungslink und lässt die Spieler
  darüber beitreten, teils mit Nickname. Julia bleibt ohne Projekt, Friday Oneshot ohne Mitglieder
  und ohne Link. Belegung in `docs/test-personas.md`.
- **Umgesetzt und gemergt.** Geleert wird per `docker exec handout_manager_db psql …`.
  *Fund:* Windows PowerShell 5.1 liest eine `.ps1` ohne BOM als Windows-1252. Umlaute aus dem
  Skript kamen deshalb verstümmelt über die API in der Datenbank an („ZwÃ¶lf“). Das Skript muss
  als UTF-8 **mit** BOM gespeichert bleiben.

### Vertagte Entscheidungen aus MVP-Schritt 2

- **Mehrere `GAME_MASTER` pro Projekt** — der UNIQUE-Constraint verhindert es nicht.
  *Für Schritt 3 entschieden:* Der Einladungslink legt immer `PLAYER` an, es bleibt bei einem
  Spielleiter. Offen bleibt es für eine spätere Übergabe oder Co-Spielleiter.
- ~~**Nickname ändern**~~ — *geplant in Schritt 3* (Abschnitt „MVP-Schritt 3 (geplant)“).
- **E-Mail-Einladung** als zweiter Weg neben dem Link — eigener Schritt nach Schritt 3, falls sich
  im Einsatz zeigt, dass sie gebraucht wird. Voraussetzungen dann: immer gleiche Antwort (keine
  Enumeration), Ablauf, Zurückziehen, Obergrenze gegen Spam.
- **Sperrliste** („darf nie wieder beitreten“) — nur, falls sich im Einsatz zeigt, dass Erneuern
  des Links nach dem Entfernen nicht reicht.
- **Freigaben beim Entfernen und Verlassen mitlöschen** (ab Schritt 5): `permission` hängt am
  Benutzer und an der Resource, nicht an der Membership — die Kaskade räumt sie beim Entfernen
  aus einem Projekt **nicht** ab. Das muss der Service tun.
- **Spielleiter-Status weitergeben** statt die Kampagne beim Kontolöschen mitzulöschen. Hängt an
  „mehrere `GAME_MASTER`“, frühestens nach Schritt 3.
- **`resource.created_by` → `ON DELETE SET NULL`**, sobald jemand anderes als der Spielleiter
  Resources anlegen kann oder der Status weitergegeben wird. Dafür muss die Spalte ihr
  `NOT NULL` verlieren (eigene Migration); das Frontend zeigt dann etwa „gelöschter Benutzer“.
- ~~**N+1 bei der Mitgliederliste**~~ — *erledigt in `feature/membership-backend`:* eine Abfrage
  für die Memberships, eine für die Benutzer (`findAllById`).
- **Datum der letzten Inhaltsänderung** in der Übersicht (Schritt 4). Zwei Wege: bei jeder
  Resource-Änderung am Projekt mitschreiben, oder beim Abrufen berechnen. Haken beim Berechnen:
  Eine **gelöschte** Resource hinterlässt keine Spur.
- **Zufällige IDs (UUIDs)** statt fortlaufender, falls das Repo öffentlich betrieben wird —
  fortlaufende IDs verraten grob die Anzahl der Projekte.
- ~~**`ProjectResponseDTO.from(ProjectSummary)`**~~ — *erledigt in `feature/project-details`.*

### Offene Punkte aus MVP-Schritt 2 im Frontend

- **Was die Startseite zeigt** — offen, entschieden wird am Ende (Schritt 6 oder 7). Verworfen: „zuletzt
  benutzt“ im Local Storage (nur pro Browser) oder an der Membership (`GET` mit Nebenwirkung);
  „die drei neuesten“ nach `id` als Platzhalter wurde nicht gebaut, weil das Anpinnen es ersetzt.
- **Anpinnen** an der Membership (Spalte, Migration, Endpunkt) — am Ende (Schritt 6 oder 7).
- **`watch` auf `projectId` in der `ProjectView`**, sobald es Links von einem Projekt zum anderen
  gibt: Vue verwendet die Komponente dann weiter, `onMounted` läuft nicht erneut.
- **Markierung in der Navbar auf der Detailseite fehlt** — `active-class` greift nur für dieselbe
  oder eine Kind-Route, `/projects/:projectId` ist keine Kind-Route von `/projects`. Die Navbar ist
  ohnehin ein Entwicklungsstand.
- **`role="status"` zuverlässig ansagen:** ein leeres Element, das immer im DOM steht und nur
  seinen Text wechselt, statt es per `v-if` einzufügen.
- **Bestehende Einstellungs-Abschnitte** (`UserNameSection`, `PasswordSection`,
  `DeleteAccountSection`) prüfen, ob sie `role="alert"` und `role="status"` schon haben — nur
  vermutet, nicht nachgesehen.
- **Icon-Bibliothek** (etwa `lucide-vue-next`) statt des eigenen Zahnrad-SVGs, falls weitere Symbole
  dazukommen.

### Testabdeckung

303 Tests — 244 Unit-, Web- und Kontext-Tests im Backend, 15 Integrationstests, 44 im Frontend.
*(Aus den Branches zusammengezählt; die tatsächlichen Zahlen stehen im Testlauf.)*
Alle Sicherheitsentscheidungen sind maschinell abgesichert:

| Klasse | Tests | Ebene | Kernaussagen |
|---|---|---|---|
| `JwtServiceTest` | 4 | Unit (BE) | Signaturprüfung greift, Manipulation wird erkannt, Ablauf wirkt |
| `RefreshTokenServiceTest` | 8 | Unit (BE) | Klartext landet nie in der DB, Widerruf wird *gespeichert*, Grund wird festgehalten, `revokeAllTokens` erfasst jedes Token |
| `JwtPropertiesTest` | 3 | Unit (BE) | Ein Secret von 43 Zeichen verhindert den Start, ein fehlendes ebenso, `Duration` wird aus `15m`/`14d` gebunden, die Meldungen sind englisch |
| `UserServiceTest` | 11 | Unit (BE) | Passwort wird gehasht, E-Mail normalisiert, jede Änderung verlangt das Passwort, bei falschem Passwort wird das neue nicht einmal gehasht, beim Kontolöschen erst Projekte dann Benutzer (`InOrder`) |
| `MembershipServiceTest` | 31 | Unit (BE) | Leerer Nickname wird `null` — beim Anlegen und beim Ändern —, echter Name bleibt unverändert, `userId` und `projectId` landen im richtigen Feld, 404 vor 403, Liste mit Spielleiter zuerst und nach Anzeigename samt Umlaut, Entfernen und Verlassen mit 409 für den Spielleiter, Ziel nur aus dem eigenen Projekt, Fehlerfälle löschen und speichern nichts, `isCurrentUser` nie fest eingetragen |
| `InviteLinkServiceTest` | 26 | Unit (BE) | Nur der Spielleiter erzeugt, liest und schaltet ab, Laufzeit aus den Properties, abgelaufener Link liefert beim Abrufen `null` und bei Vorschau und Beitritt 410, unbekannter 404, bestehendes Mitglied behält seine Rolle ohne zweite Membership |
| `ProjectTest` | 5 | Unit (BE) | `hasActiveInviteToken` mit festen Zeitpunkten |
| `ProjectServiceTest` | 26 | Unit (BE) | Ersteller wird `GAME_MASTER` mit der ID des gespeicherten Projekts, Rolle kommt aus der Membership, Übersicht in einer Abfrage, 404 vor 403, Fehlerfälle speichern und löschen nichts, nur Spielleiter-Projekte werden mit dem Konto gelöscht, Spielsystem und Beschreibung im richtigen Feld und leer als `null` — beim Anlegen und beim Ändern; die Zugriffsprüfung kommt seit Schritt 3 gestubbt aus dem `MembershipService` |
| `StringUtilTest` | 4 | Unit (BE) | `null`, `""` und Leerraum (mit Tabulator) werden `null`, ein echter Wert bleibt mit Leerzeichen unverändert |
| `AuthServiceTest` | 11 | Unit (BE) | Keine Enumeration, Rotation entwertet das *alte* Token, Logout wirft nie, Variante B in der richtigen Reihenfolge |
| `PasswordResetServiceTest` | 8 | Unit (BE) | Unbekannte E-Mail bewirkt *nichts*, Link im Ereignis und gespeicherter Hash gehören zusammen, die Adresse im Ereignis ist die normalisierte, offene Tokens werden entwertet, Reihenfolge beim Einlösen |
| `PasswordResetMailListenerTest` | 1 | Unit (BE) | Empfänger und Link gehen in dieser Reihenfolge an den `EmailSender` — beide sind Strings, ein Vertauschen kompiliert |
| `AuthControllerTest` | 20 | Web-Layer (BE) | Statuscodes, Cookie-Attribute, Refresh-Token *nicht* im Body, 400 statt 500 bei fehlendem Reset-Token, jedes Pflichtfeld von Login und Registrierung mit englischem Meldungstext |
| `UserControllerTest` | 13 | Web-Layer (BE) | 403 statt 401 bei falschem Passwort, Passwort-Hash verlässt den Server nie, Cookie wird beim Löschen entfernt, fehlendes Passwort gibt 400 statt 403 |
| `ProjectControllerTest` | 26 | Web-Layer (BE) | 201/200/204 je Endpunkt, Felder auf dem Draht inklusive Spielsystem und Beschreibung, leere Übersicht ist 200, 404 und 403 mit festem Titel, 400 und 401 erreichen den Service nicht |
| `InviteLinkControllerTest` | 23 | Web-Layer (BE) | 201/200/204 je Endpunkt, Token und Ablauf auf dem Draht, 404 und 410 mit festem Titel, Beitritt 201 neu gegen 200 schon Mitglied, 400 mit Meldungstext, 400 und 401 erreichen den Service nicht |
| `MembershipControllerTest` | 23 | Web-Layer (BE) | 200/204 je Endpunkt, Argumente in der richtigen Reihenfolge an den Service, 404/403/409 mit festem Titel, `/me` landet nicht bei `{membershipId}`, 400 und 401 erreichen den Service nicht |
| `BackendApplicationTests` | 1 | Kontext (BE) | Der vollständige Kontext startet — also ist jede Bean verdrahtet und die Fail-Fast-Konfiguration vollständig mit Werten versorgt |
| `AuthFlowIT` | 4 | Integration (BE) | Registrierung gibt keine Tokens, Cookie-Attribute stimmen, Rotation entwertet das alte Token, Logout wirkt, geschützter Endpunkt ohne Token gibt 401 |
| `AccountDeletionIT` | 3 | Integration (BE) | `ON DELETE CASCADE` räumt `refresh_token` und `password_reset_token` mit — und die Zeilen waren vorher nachweislich da; Spielleiter-Konto nimmt Projekt und alle Memberships mit, der Spieler bleibt; Spieler-Konto nimmt nur die eigene Membership mit, das Projekt funktioniert weiter |
| `PasswordResetFlowIT` | 3 | Integration (BE) | Ganze Strecke über echte DB, Link nur einmal einlösbar, bestehende Sitzungen danach entwertet, `AFTER_COMMIT` und `@Async` belegt |
| `ProjectFlowIT` | 2 | Integration (BE) | Ganze Strecke vom Anlegen bis zum Löschen, Absätze überstehen `TEXT`, nach dem Löschen 404 und leere Übersicht, Leerraum landet als `null` in der Datenbank |
| `ProjectAccessIT` | 2 | Integration (BE) | Fremd und unbekannt geben 404 mit gleichem Body, Fremder bekommt auch beim Ändern 404 statt 403, Spieler liest mit Rolle `PLAYER`, bekommt beim Ändern und Löschen 403 — und der Name ist danach unverändert |
| `ProjectDeletionIT` | 1 | Integration (BE) | Projekt löschen räumt alle Memberships ab — die vorher nachweislich da waren —, die Benutzer bleiben |
| `interceptors.spec.ts` | 3 | Unit (FE) | Ein Refresh bei parallelen 401ern, kein Refresh ohne Not, geordneter Abgang bei Fehlschlag |
| `userStore.spec.ts` | 6 | Unit (FE) | Antworten werden übernommen statt nachgeladen, neuer Token landet im `authStore`, Löschen leert Profil *und* Sitzung |
| `PasswordField.spec.ts` | 4 | Unit (FE) | Umschalter wechselt den Typ, Modell läuft über zwei Ebenen durch, Längenregel und `autocomplete` hängen an `purpose` — beide Seiten geprüft |
| `PasswordSection.spec.ts` | 3 | Komponente (FE) | Argumentreihenfolge an den Store, beide Felder werden geleert, nach einem Fehlschlag erscheint die Erfolgsmeldung *nicht* |
| `UserNameSection.spec.ts` | 3 | Komponente (FE) | Argumentreihenfolge, Passwortfeld wird geleert, Fehler statt Bestätigung bei Ablehnung |
| `DeleteAccountSection.spec.ts` | 3 | Komponente (FE) | Weiterleitung mit `deleted=1` nach Erfolg — und **keine** Weiterleitung bei Fehlschlag |
| `projectStore.spec.ts` | 8 | Unit (FE) | Reihenfolge der vier Argumente beim Anlegen, Ersetzen und Löschen über die `id` statt die Position, Projekt außerhalb der Liste ändert sie nicht, Fehlschlag ändert nichts, `clearProjects` leert beides, Spielsystem und Beschreibung gehen an ihren eigenen Pfad mit ihrem eigenen Feldnamen |
| `DeleteProjectSection.spec.ts` | 3 | Komponente (FE) | Button bleibt bei abweichender Großschreibung gesperrt, nach Erfolg zur Startseite, bei Fehlschlag **keine** Navigation |
| `CreateProjectForm.spec.ts` | 4 | Komponente (FE) | Reihenfolge der vier Argumente (Beschreibung über das `<textarea>`), Weiterleitung auf die zurückgegebene ID, Fehlschlag ohne Navigation, Abbrechen ist `type="button"` |
| `RenameProjectSection.spec.ts` | 3 | Komponente (FE) | Feld mit aktuellem Namen vorbefüllt, ID und neuer Name an den Store, Fehler ohne Bestätigung |
| `UpdateGameSystemSection.spec.ts` | 2 | Komponente (FE) | Leeres Feld bei `null`, ID und Wert an `updateGameSystem`, Fehler ohne Bestätigung |
| `UpdateDescriptionSection.spec.ts` | 2 | Komponente (FE) | Leeres Feld bei `null`, Absätze kommen unverändert bei `updateDescription` an, Fehler ohne Bestätigung |

**Werkzeuge Backend:** Mockito nur dort, wo eine Abhängigkeit Verhalten hat — reine Datenhalter
mit `new`, was bedeutet, dass der Prüfling von Hand konstruiert wird. `ArgumentCaptor`, um zu
prüfen was der Code *erzeugt* hat; zwei Captor zusammen, um eine Zusage zu belegen, die keiner
allein zeigt. `InOrder`, wenn die Reihenfolge die Aussage ist. `verify(…, never())` für den
Nachweis, dass etwas *nicht* passiert. `ReflectionTestUtils` für generierte IDs.
`@WebMvcTest` mit `@Import` der Sicherheitskomponenten und `@MockitoBean` für jeden Service des
Controllers.

**Werkzeuge Frontend:** Zwei Mock-Ebenen, je nachdem wo der Prüfling liegt — Axios-Adapter für
die Interceptors selbst, Modul-Mock für Stores und Komponenten. `vi.hoisted` für gemockte
Module, Reset der Modul-Singletons im `beforeEach`. Details im Cheatsheet.

**Nachweis durch absichtliches Brechen:** Der Test der Refresh-Sperre wurde einmal ohne die
Sperre laufen gelassen und zeigte wie erwartet zwei Refreshes statt einem. Erst damit ist das
Grün eine Aussage.

### Vertagte Tests (bewusst später)

*Geschlossen in `chore/integration-tests`: Datenbankschicht und Kaskade, der Testcontainers-
Durchstich, der Nachweis für `AFTER_COMMIT` und `@Async`, die `JwtProperties`-Validierung.
Geschlossen in `chore/validation-tests`: Login- und Registrierungs-Validierung, die
Einstellungs-Komponenten. Geschlossen in `chore/project-integration-tests`: die
Integrationstests für MVP-Schritt 2.*

- **Kaskade auf `resource` und `permission`** beim Projekt- und Kontolöschen, als
  Integrationstest, sobald es das Resource-Feature gibt. Bis dahin fehlt der Endpunkt, und die
  Spalten für SQL-Inserts müssten geraten werden.
- **`ProjectView`** — dass `/projects/abc` „Project not found.“ zeigt, **ohne** `loadProject`
  aufzurufen (der anfängliche `.value`-Fehler bei `isValidProjectId`). Vertagt, weil sich die
  Struktur der Seite mit Mitgliedern und Resources noch ändert.
- **`ProjectCard`, `ProjectSettings`, `ProjectNameField`, `ProjectNickNameField`** sind bewusst
  ungetestet — keine Verzweigung, ein Test würde nur Markup festnageln.

- **Der Fall „kein `@Transactional` am Service"** — dann dürfte gar keine Mail rausgehen, weil
  ein `@TransactionalEventListener` ohne Transaktion stumm nichts tut. Mit dem Mail-Mock in der
  Basisklasse wäre das jetzt prüfbar; bisher nur durchdacht, nicht getestet.
- **`FormField`, `EmailField` und `UserNameField` sind ungetestet** — sie enthalten keine
  Verzweigung, nur Deklarationen. Geprüft wird sie indirekt über `PasswordField.spec.ts`, das
  durch beide Ebenen hindurch arbeitet. Ein eigener Test würde dort Markup festnageln, ohne eine
  Aussage zu gewinnen.
- **Frontend sonst:** Die zwei Reset-Komponenten und die Reset-Actions im `authStore` sind
  ungetestet. Die Actions sind je ein `client.post` ohne Logik — ein Test würde nur prüfen, dass
  Axios gerufen wird. Playwright ist eingerichtet und ungenutzt; ein Ende-zu-Ende-Test
  „Anmelden bis geschützte Seite" wäre der erste sinnvolle.

### Offene Punkte im Auth-Umfeld

- **`EmailSender` wird von keinem Test mehr durchlaufen.** Seit der Mail-Mock in der
  IT-Basisklasse steht, prüft nichts mehr, dass die Klasse eine `SimpleMailMessage` korrekt
  befüllt und `MailException` schluckt. Sie ist ein dünner Wrapper, und abgedeckt war sie vorher
  auch nicht — besser wird es dadurch nicht. Ein eigener Unit-Test mit gemocktem
  `JavaMailSender` wäre die Lösung.
- **`UserDetailsServiceAutoConfiguration` in den `@WebMvcTest`-Schnitten.** Für die Anwendung
  abgeschaltet (Abschnitt 8); ein Schnitt-Test übernimmt den `exclude` der Anwendungsklasse aber
  nicht und legt weiter einen In-Memory-Benutzer an. Harmlos, weil Testvorrichtung — notiert,
  damit die Log-Zeile nicht als offener Fehler gelesen wird.
- **Aufräumjob** für abgelaufene und verbrauchte Token-Zeilen — betrifft jetzt **zwei** Tabellen,
  `refresh_token` und `password_reset_token`. Erst dann lohnt sich ein Index auf `expires_at`.
- **Echter E-Mail-Anbieter:** eigene Domain mit SPF-, DKIM- und DMARC-Einträgen. Am Code ändert
  der Wechsel nichts (SMTP bleibt SMTP), die DNS-Arbeit ist der eigentliche Aufwand.
- **„30 minutes" steht fest im Markup.** Die Laufzeit des Reset-Tokens ist über
  `handout-manager.password-reset.token-ttl` konfigurierbar, der Text in `ForgotPasswordForm`
  nennt sie aber als Zahl. Wird die Laufzeit geändert, lügt die Oberfläche. Saubere Lösung wäre,
  die Dauer vom Server mitzuliefern — für eine Zeile Text unverhältnismäßig, deshalb notiert
  statt behoben.
- **HTML-Mails:** `SimpleMailMessage` liefert reinen Text. Für gestaltete Mails bräuchte es
  `MimeMessage` und einen Template-Mechanismus — lohnt erst bei mehreren Mail-Arten.
- **`reason`-Spalte für `password_reset_token`**, falls die Doppelbedeutung von `used_at`
  („eingelöst" gegen „ersetzt") je störend wird.
- **`equals` / `hashCode`** an den Entities — bei generierten IDs ein eigenes Thema mit
  Fallstricken. Erstmals aufgefallen beim Testen der Rotation: Zwei über eine Hilfsmethode
  erzeugte `RefreshToken`-Objekte sind für Mockito verschieden.
- **`MissingRequestCookieException`-Handler** meldet „Refresh failed" — passt weiterhin, weil
  der Refresh der einzige Endpunkt mit Pflicht-Cookie ist.
- **Framework-Fehler jenseits von 404** (405, 415) liefern weiterhin Springs Standardformat.
  Behebbar durch Erben von `ResponseEntityExceptionHandler`, was aber die bestehenden Handler
  umbaut. Bewusst vertagt.
- **`.env` / `.env.example`** anlegen, sobald das Backend containerisiert wird
  (`.gitignore` ist bereits vorbereitet).
- **Mockito-Selbstattachierung:** Warnung beim Testlauf, künftige JDK-Versionen verbieten das
  dynamische Laden von Agenten. Lösung ist eine Surefire-Konfiguration mit `-javaagent`.
  Unkritisch bis das JDK es tatsächlich blockiert.

### Erledigt seit dem letzten Stand

- **Postman-Collection** nach `docs/` exportiert. *Dabei aufgeräumt:* Die Bearer-Auth liegt
  jetzt auf der **Collection**, nicht in jedem Request — und ein `auth`-Block mit *leerem* Token
  am Request überschreibt die Collection-Einstellung, statt sie zu erben. Die Requests müssen
  deshalb ausdrücklich auf „Inherit auth from parent" stehen. Ein Query-Parameter
  `?Authorization=Bearer` war als Überrest in einer URL stehen geblieben.
- **`MeController`** ersetzt durch `GET /api/users/me`. `HomeView` liest aus dem `userStore`;
  die `AppNavbar` filtert nach Anmeldestand.
- **Prettier und `.vscode/settings.json`** auf `main` eingeführt. *Dabei gelernt:* Ein
  `.gitignore`-Muster mit Schrägstrich am Ende (`.vscode/`) schließt das ganze Verzeichnis aus —
  Git steigt nicht hinein, und keine Ausnahme weiter unten kann eine Datei zurückholen. Nötig
  ist `**/.vscode/*` plus `!`-Ausnahmen je Datei, im Monorepo zusätzlich in der `.gitignore` des
  Unterordners.
- **`findByUserId` auf nicht widerrufene Tokens eingeschränkt**
  (`findByUserIdAndRevokedAtIsNull`) — gebraucht für „alle Tokens widerrufen".

---

*handout-manager · Projektplanung · MVP-Schritt 1 (Auth) abgeschlossen · MVP-Schritt 2 (Projekte) abgeschlossen, inklusive Projektdetails und Integrationstests · MVP-Schritt 3 (Mitglieder) im Backend abgeschlossen*
