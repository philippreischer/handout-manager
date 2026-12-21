# handout-manager — Naming Conventions Cheatsheet

**v1.5 · in Verwendung**

Analog zum A11yForge-Cheatsheet. Generische Konventionen übernommen, Domänen-Glossar neu auf dieses Projekt gemünzt.

---

## Grundregeln

- Alles auf **Englisch** (Bezeichner, Kommentare, Commits) — auch in SQL-Migrationen,
  Konfigurationsdateien und `.gitignore`. **Ausnahme:** Planungs- und Konzeptdokumente
  (`handout-manager-planning.md`, dieses Cheatsheet) sind auf Deutsch.
- Keine Abkürzungen außer etablierte: `id`, `url`, `html`, `jwt`, `api`, `dto`.
- Booleans mit Präfix: `is` / `has` / `should` / `can` — z. B. `isGameMaster`, `hasAccess`, `canView`.
- Domänenbegriffe konsistent über **alle** Schichten. Nie synonymisch mischen (siehe Glossar).
- **Kommentare halten Randbedingungen fest, nicht was der Code tut.** Ein Kommentar, der die
  Zeile paraphrasiert, ist Ballast — der Code sagt es schon. Wertvoll ist ein Kommentar, der
  eine nicht offensichtliche Reihenfolge, eine Framework-Eigenheit oder einen Grund *gegen* die
  naheliegende Lösung festhält: genau das bewahrt davor, den Fehler in drei Monaten erneut zu
  bauen. Maßstab: Würde ein Aufräumen ohne diesen Kommentar etwas kaputtmachen? Dann bleibt er.
- **Widersprechen sich Ziele, gilt diese Reihenfolge:**
  1. **Sicherheit** geht vor Einfachheit, Lesbarkeit und dem Vermeiden von Doppelung.
  2. **Einfachheit und Lesbarkeit** gehen vor dem Vermeiden von Doppelung.
  3. Erst wenn beides erfüllt ist, wird **Doppelung** so weit wie möglich vermieden.

  Konsistenz zählt zur Lesbarkeit: Gleichartiges verhält sich gleich, auch wenn eine Abweichung
  weniger Arbeit wäre. Beispiele: `findProjectOrThrow` steht privat in zwei Services statt
  einmal öffentlich (Sicherheit); `MembershipNickNameRequestDTO` gleicht
  `InviteLinkJoinRequestDTO`, bleibt aber ein eigenes DTO (Lesbarkeit); die Nickname-Endpunkte
  geben 200 mit dem Eintrag zurück wie `PATCH …/name`, obwohl 204 weniger Arbeit gewesen wäre
  (Konsistenz).

---

## Domänen-Glossar — feste Begriffe

Diese Begriffe konsistent über alle Schichten verwenden — Entity `Resource`, Tabelle `resource`, JSON `resource`, URL `/api/resources`. Synonyme strikt vermeiden.

| Begriff | Bedeutung | Verbotene Synonyme |
|---|---|---|
| **User** | Registriertes Konto. Kann je Projekt Game Master oder Player sein. | account, member, person |
| **Project** | Eine Spielrunde / Kampagne, von einem Game Master geführt. | campaign, game, table, session |
| **Membership** | Teilnahme eines Users an einem Project; trägt `role` und projektbezogenen `nickName`. | member, participant, enrollment |
| **MembershipRole** | Enum auf der Membership: `GAME_MASTER` / `PLAYER`. (System-/Admin-Rollen später separat am User als `UserRole`.) | rank, level, type |
| **Resource** | Ein Inhalt in einem Project: Notiz, Handout oder hochgeladene Datei (konsolidiert). | document, asset, item, file, handout |
| **ResourceType** | Enum: `NOTE` / `HANDOUT` / `FILE`. | kind, category, format |
| **Permission** | Explizite Freigabe (Whitelist), dass ein User eine Resource sehen darf. | access, grant, acl, whitelist |

Merke: **Handout** und **Note** sind *Werte* von `ResourceType`, keine eigenen Entitäten — die Entität heißt immer `Resource`.

---

## Java · Spring Boot

| Element | Regel | Beispiel |
|---|---|---|
| Klasse | PascalCase | `ResourceService` |
| Interface | PascalCase | `PermissionRepository` |
| Exception | PascalCase + `Exception` | `ResourceNotFoundException` |
| Konfigurationsklasse (Werte) | PascalCase + `Properties` | `JwtProperties` |
| Konfigurationsklasse (Beans) | PascalCase + `Config` | `SecurityConfig` |
| Fabrik für ein technisches Artefakt | PascalCase + `Factory` | `RefreshCookieFactory` |
| Zustandsloser statischer Helfer | PascalCase + `Util` | `SecureTokenUtil` |
| Ereignis | PascalCase + `Event`, Verb in der Vergangenheit | `PasswordResetRequestedEvent` |
| Ereignis-Empfänger | PascalCase + `Listener` | `PasswordResetMailListener` |
| Enum-Typ | PascalCase | `ResourceType`, `MembershipRole` |
| Enum-Wert | UPPER_SNAKE | `GAME_MASTER` |
| Methode | camelCase, Verb zuerst | `grantPermission()` |
| Variable / Feld | camelCase | `passwordHash` |
| Konstante | UPPER_SNAKE | `MAX_UPLOAD_SIZE` |
| Package | lowercase | `at.handoutmanager.backend.resource` |
| Boolean | `is` / `has`-Präfix | `isGameMaster`, `hasAccess` |

- **Service-Methoden:** Verb zuerst — `createProject`, `uploadResource`, `grantPermission`, `revokePermission`, `findVisibleResources`.
- **Repository-Methoden:** Spring-Data-Konvention — `findByProjectId`, `existsByUserIdAndResourceId`, `findByEmail`.
- **`Properties` vs. `Config`:** `…Properties` ist ein typisiertes Abbild von
  Konfigurationswerten (`@ConfigurationProperties`) — reine Daten. `…Config` definiert Beans
  (`@Configuration`) — Verhalten. Die Trennung macht am Namen sichtbar, worum es sich handelt.
- **Standardwerte einer `…Properties`-Klasse stehen direkt am Feld**
  (`private Duration ttl = Duration.ofDays(7);`), derselbe Wert zusätzlich in
  `application.properties`, damit man ihn dort findet. `@Validated` nur, wenn es eine Bedingung
  zu prüfen gibt.
- **Alle eigenen Properties liegen unter dem Präfix `handout-manager.`** —
  `handout-manager.jwt.secret`, `handout-manager.cookie.secure`, `handout-manager.email.from`.
  Damit sind sie von Springs eigenen (`spring.*`) und von denen jeder Bibliothek getrennt, und
  ein Blick in die Datei zeigt, was *uns* gehört.
- **`Util` nur für zustandslose statische Helfer** — `final`, privater Konstruktor, keine
  Spring-Bean. Nicht für Klassen, die Konfiguration halten oder Beans sind: `JwtService` heißt
  deshalb nicht `JwtUtil`. Ein statischer Helfer hat einen praktischen Vorteil in Tests: Er wird
  nicht gemockt, also prüft der Test das echte Verhalten mit — bei `SecureTokenUtil.hash` ist
  genau das der Punkt.
- **Eine `…Factory` liegt bei dem, was sie baut, nicht bei dem, der sie benutzt.**
  `RefreshCookieFactory` baut Refresh-Cookies und gehört deshalb nach `security`, obwohl
  `AuthController` und `UserController` sie aufrufen. Dieselbe Regel entschied, dass
  `CookieProperties` von `auth` nach `security` wanderte: Die Fabrik hängt davon ab, und läge
  die Konfiguration weiter in `auth`, zeigte die Abhängigkeit von der Mechanik zum
  Anwendungsfall — also gegen die dokumentierte Richtung.
- **Ein Event heißt nach dem, was geschehen *ist*; ein Listener nach dem, was er damit *tut*.**
  `PasswordResetRequestedEvent` stellt eine Tatsache fest — `SendPasswordResetMailEvent` wäre ein
  Auftrag, bei dem der Absender die Aufgabe des Empfängers festlegt. Der Listener heißt
  `PasswordResetMailListener` und nicht `PasswordResetRequestedListener`: Sonst ist beim zweiten
  Zuhörer auf demselben Ereignis (Audit, Metrik) kein Name mehr frei. **Beide liegen im Package,
  das das Ereignis veröffentlicht**, nicht bei der Infrastruktur, die der Listener aufruft —
  sonst müsste Infrastruktur ein Ereignis aus einem Anwendungsfall importieren.
- **Trägt ein `record` ein Geheimnis, braucht er ein eigenes `toString()`.** Die erzeugte
  Fassung gibt *alle* Felder aus; eine einzige Debug-Zeile schreibt damit ein Token, das in der
  Datenbank nur als Hash liegt, im Klartext ins Log. Gilt für alles, was ein Nachweis ist —
  Tokens, Links mit Token, Passwörter. Eine E-Mail-Adresse ist keiner und darf drinbleiben.
- **`@Size` braucht `@NotBlank` daneben.** Jakarta Validation prüft eine Größe nur, wenn ein
  Wert vorhanden ist — `null` kommt durch jedes `@Size` und `@Min`. Wo ein Wert verpflichtend
  *und* begrenzt ist, stehen beide Annotationen. *Preis davon:* Ein **leerer** String verletzt
  beide, und eine Feld→Meldung-Abbildung kann nur eine der zwei tragen — welche, legt Hibernate
  Validator nicht fest. Dieser eine Fall ist deshalb kein Testfall.
- **Importpfade von Spring-Klassen unter Boot 4 nachsehen, nicht aus dem Gedächtnis schreiben.**
  Boot 4 hat Autokonfiguration und Testunterstützung in eigene Module umsortiert; die Pfade aus
  Boot-3-Beispielen im Netz stimmen nicht mehr, und die IDE bietet teils ähnlich benannte Pakete
  an, die etwas anderes sind. Beispiele in der Planungsdatei, Abschnitt CI.
- **DTOs:** Suffix `Request` / `Response` **+ `DTO`** — `ProjectCreateRequestDTO`, `ResourceResponseDTO`, `LoginRequestDTO`, `LoginResponseDTO`.
  DTOs leben auf der **Controller-Ebene**, nicht im Service: Ein Service nimmt Parameter
  entgegen, damit seine Signatur nicht von der HTTP-API abhängt. Braucht ein Service ein
  zusammengesetztes Ergebnis, ist das ein internes Record ohne `DTO`-Suffix (z. B. `AuthTokens`,
  `ProjectSummary`). Dass internes Record und DTO gerade gleich aussehen, ist kein Grund, eines
  zu streichen — sie dürfen sich unabhängig ändern.
- **Bringt das Framework eine gleichnamige Klasse mit, bekommt die eigene das Feature als
  Präfix.** `ProjectAccessDeniedException` statt `AccessDeniedException` (gibt es in Spring
  Security). Dieselbe Überlegung wie bei `email` statt `mail`.
- **Mit dem Rückgabewert von `save` weiterarbeiten**, nicht mit dem übergebenen Objekt. Bei einem
  neuen Objekt ist es dasselbe, bei einem bestehenden liefert Spring Data eine andere Instanz.
  Die Gewohnheit kostet nichts und verhindert, beim Ändern mit einer veralteten Instanz zu
  arbeiten. In einer `@Transactional`-Methode würde Hibernate eine geladene, geänderte Entität
  auch ohne `save` schreiben (*Dirty Checking*) — das `save` steht trotzdem da, damit man sieht,
  dass gespeichert wird.
- **Zugriffsprüfungen als Hilfsmethoden mit sprechendem Namen:** `…OrThrow` für „holen oder
  404“ (`findMembershipOrThrow`, `findProjectOrThrow`), `require…` für eine Bedingung, die sonst
  einen Fehler ergibt (`requireGameMaster` → 403, `requireNotGameMaster` → 409). Herausziehen,
  sobald dieselbe Zeile ein drittes Mal auftaucht. Brauchen mehrere Services dieselbe Prüfung,
  liegt sie öffentlich in dem Service, dem die Daten gehören (`MembershipService`) — aber nur,
  wenn sie ausschließlich Daten des Aufrufers liefert.
- **Keine öffentliche Methode liefert Daten per ID ohne Zugriffsprüfung (IDOR).** Was ein anderer
  Service ungeprüft aufrufen könnte, ist eine Lücke, auch wenn der heutige Aufrufer vorher prüft.
  Lieber eine private Methode doppelt (`findProjectOrThrow` im `ProjectService` und im
  `InviteLinkService`) als eine öffentliche ohne Prüfung. Ein Ziel innerhalb eines Projekts wird
  über beide IDs gesucht (`findByIdAndProjectId`), nie über seine ID allein.
- **Parameter-Reihenfolge in Service-Methoden: Aufrufer → Projekt → Ziel → Werte.**
  `removeMembership(userId, projectId, membershipId)`,
  `updateMemberNickName(userId, projectId, membershipId, nickName)`. Nicht die Spaltenreihenfolge
  der Entity: Die Werte gehören zu verschiedenen Zeilen — der Aufrufer ist nicht der Besitzer der
  Ziel-Membership. Überall gleich heißt, ein Tausch beim Aufruf fällt beim Lesen auf; den Compiler
  stören drei `Long` in falscher Reihenfolge nicht. In Repository-Methoden gilt dagegen die
  Reihenfolge aus dem Methodennamen (`findByIdAndProjectId(membershipId, projectId)`).
- **Entity-Methoden, die von der Zeit abhängen, bekommen sie als Parameter:**
  `hasActiveInviteToken(Instant now)` statt `Instant.now()` im Inneren. Der Service übergibt
  `Instant.now()`, der Test einen festen Zeitpunkt.
- **Guard Clause statt veränderlicher Variable.** Ein Sonderfall kehrt früh mit `return` zurück,
  statt in einem `if` eine Variable zu setzen, die am Ende zurückgegeben wird. Und ein `if`, das
  nur `true` oder `false` weiterreicht, wird zum Ausdruck:
  `boolean isCurrentUser = userId.equals(membership.getUserId());`.
- **Geloggt werden IDs, nie Geheimnisse oder freier Text.** Kein Token — auch nicht der im
  Klartext gespeicherte Einladungslink —, kein Nickname: Ein Zeilenumbruch darin fälscht
  Log-Zeilen (*Log Injection*). Geloggt wird nach dem `save`, damit die Zeile nur steht, wenn
  gespeichert wurde. `info` für gewollte Vorgänge, `warn` in den Exception-Handlern. Und die
  Reihenfolge der `{}` gegen die Argumente lesen: Vertauschte IDs im Log findet kein Test.
- **Mehrere Datensätze nicht einzeln laden oder löschen.** IDs sammeln, dann `findAllById` bzw.
  `deleteAllByIdInBatch` — eine Abfrage statt einer pro Datensatz (N+1). Zuordnen über eine Map
  ID → Objekt, nicht über die Position in der Liste.
- **Lambda-Parameter heißen in der Einzahl** und nie wie die Liste, über die sie laufen:
  `memberships.stream().filter(membership -> …)`. Java verbietet den gleichen Namen ohnehin.
- **Fabrikmethoden: `from` wandelt *ein* Objekt um, `of` baut aus *mehreren* Teilen zusammen.**
  `ProjectResponseDTO.from(ProjectSummary)`, `ProjectSummary.of(Project, MembershipRole)`. Am Namen
  sieht man, ob etwas zusammengesetzt wird. Eine Fabrik nimmt genau die Quellen, die ihre Felder
  tragen: Kommt ein Feld aus einer anderen Entity (die Rolle aus der Membership), gehört diese Quelle
  in die Signatur — sonst wird der Wert fest eingebaut.
- **Eine Regel, die mehrere Packages brauchen, wird ein `…Util` in `common`**, nicht kopiert und
  nicht in einem der Packages versteckt: `StringUtil.blankToNull` für „leer wird `null`“, herausgezogen,
  als nach dem Nickname auch Spielsystem und Beschreibung sie brauchten.
- **„update“ für Änderungen, „rename“ nur für Namen.** `renameProject` ändert den Namen,
  `updateGameSystem` und `updateDescription` ändern Inhalte. DTOs entsprechend:
  `ProjectRenameRequestDTO`, `ProjectGameSystemUpdateRequestDTO` — immer mit `Project` vorn.
- **Langer Text: Spalte `TEXT`, Grenze im DTO, an der Entity `columnDefinition = "TEXT"`.** Hibernate
  erwartet für einen `String` sonst `VARCHAR(255)`, und `ddl-auto=validate` kann beim Start
  scheitern. Die Grenze im DTO lässt sich ändern, ohne zu migrieren.

### Package-Struktur (feature-basiert)

```
at.handoutmanager.backend
├── auth           (Anwendungsfall: Controller, DTOs, AuthService, Passwort-Reset)
├── user
├── project
│   └── invite     (Einladungslink: Service, Controller, DTOs, Exceptions)
├── membership
├── resource
├── permission
├── security       (Mechanik: JWT, SecurityConfig, Filter, RefreshToken, Cookie-Fabrik,
│                   SecureTokenUtil)
├── email          (ausgehende Infrastruktur: EmailSender, EmailProperties)
├── config         (app-weite Konfiguration, z. B. JPA Auditing, AsyncConfig)
└── common         (geteilte Exceptions, Hilfen, GlobalExceptionHandler)
```

**Unterpackage, wenn ein Teil eines Features eine eigene Gruppe von Klassen mitbringt.**
`project.invite` hält den Einladungslink — Properties, Service, Controller, DTOs, Exceptions.
Fachlich gehört er zum Projekt (er liegt an der Tabelle `project`), zwischen den
Projekt-Klassen ginge er aber unter. Ein Unterpackage darf vom Oberpackage abhängen, nicht
umgekehrt.

**Was nach `common` kommt:** was mehrere Feature-Packages brauchen, oder was sonst einen Kreis
zwischen Packages erzeugen würde. `StringUtil` nutzen mehrere Packages;
`ProjectNotFoundException` und `ProjectAccessDeniedException` werfen `project` und `membership`
— lägen sie in `project`, müsste `membership` von `project` abhängen, und das ist schon die
Gegenrichtung. Eine Exception, die nur ein Package wirft, bleibt dort: `UserNotFoundException`
in `user`, `InvalidInviteLinkException` in `project.invite`, `MembershipNotFoundException` in
`membership`. Dass der `GlobalExceptionHandler` in `common` sie importiert, ändert daran
nichts — er hängt ohnehin von den Feature-Packages ab.

**`auth` vs. `security`:** `auth` ist der Anwendungsfall (anmelden, registrieren, Token
erneuern, abmelden, Passwort zurücksetzen), `security` die Mechanik dahinter (Token bauen und
prüfen, Requests filtern, Spring Security konfigurieren). Derselbe Schnitt wie zwischen
Controller und Service, eine Ebene höher. Beide sind gültige Commit-Scopes.

**Woran man entscheidet, ob etwas nach `security` gehört:** Taucht es in *keinem* fachlichen
Anwendungsfall auf, sondern nur in der Mechanik? `RefreshToken` ja — der Filter und die
Sicherheitskette fassen es an. `PasswordResetToken` **nein** — es kommt in genau einem
Anwendungsfall vor und liegt deshalb in `auth`, obwohl es dem Refresh-Token äußerlich gleicht.
Ähnlichkeit in der Technik ist keine Ähnlichkeit in der Zuständigkeit.

**`email` statt `mail`:** Spring Boot bringt selbst eine Klasse `MailProperties` mit. Ein
eigenes Package `mail` mit einer gleichnamigen Klasse ergäbe zwei davon im Projekt, und beim
Import greift man irgendwann zur falschen. Sollte später ein zweiter Kanal dazukommen, wäre
`notification` das Dach darüber — heute wäre dieser Name ein Versprechen, das der Inhalt nicht
hält.

---

## Vue 3 · Frontend

| Element | Regel | Beispiel |
|---|---|---|
| Komponenten-Datei | PascalCase.vue | `ResourceList.vue` |
| Komponenten-Tag | PascalCase | `<ResourceList />` |
| Unterordner in `components/` | nach Rolle, lowercase | `components/auth/`, `components/layout/`, `components/settings/`, `components/ui/` |
| Composable | `use` + camelCase | `usePermissions()` |
| Pinia-Store — Export | `use…Store` | `useAuthStore` |
| Pinia-Store — Datei | `<bereich>Store.ts` | `authStore.ts`, `userStore.ts` |
| Pinia-Store — id | der Bereich, ohne Suffix | `defineStore('auth', …)` |
| ref / reactive | camelCase | `selectedResource` |
| Props | camelCase | `defineProps<{ projectId: number }>` |
| Emits | kebab-case, Verb | `'permission-granted'`, `'resource-created'` |
| Event-Handler | `on` / `handle` + Verb | `handleResourceCreate()` |
| Router-Meta-Feld | camelCase | `requiresAuth`, `guestOnly` |
| Konstante | UPPER_SNAKE | `DEFAULT_THEME` |
| Util-Datei | camelCase.ts, unter `utils/` | `formatMembershipRole.ts` |
| Typ-Datei | ein Bereich je Datei, unter `types/` | `types/project.ts`, `types/membership.ts` |
| Route mit Parameter | Name in der Einzahl, Parameter wie im Backend | `project` → `/projects/:projectId` |

- **Store-Datei gegen Store-Export:** Die Datei heißt `authStore.ts`, nicht `useAuthStore.ts` —
  ein `use`-Präfix beschreibt eine Funktion, keine Datei. Der Export behält es.
  *Beim Umbenennen beachten:* Pfade, die als Zeichenkette in `vi.mock('…')` stehen, fasst kein
  IDE-Rename an; und ein Typ-Import in einer Testdatei fällt dem `type-check` auf, nicht dem
  Testlauf. Beide Fälle existieren, und sie werden von verschiedenen Werkzeugen gefunden.
- **Welcher Store:** Der Store spiegelt das Backend-Package des Endpunkts. Alles unter
  `/api/auth` gehört in den `authStore`, alles unter `/api/users` in den `userStore` — auch
  wenn die Antwort anderes enthält, als der Name erwarten lässt (der Passwortwechsel liegt im
  `userStore` und gibt ein Token zurück).
- **Views** unter `views/`, wiederverwendbare Komponenten unter `components/`, dort nach Rolle
  gruppiert. Eine View ist der **Rahmen** (Layout, Seitenstruktur), die Komponente der
  **Inhalt** — `AuthView.vue` hält die zentrierte Karte, `LoginForm.vue` das Formular darin.
  Eine neue Auth-Seite braucht deshalb **keine neue View**, nur eine Komponente und eine Route.
  Hat eine Seite mehrere unabhängige Formulare, bekommt **jedes seine eigene Komponente**
  (`components/settings/PasswordSection.vue`): Dann hält jede Datei genau einen Satz
  Zustände — `password`, `isSubmitting`, `errorMessage` — statt ein halbes Dutzend mit
  Präfixen (`passwordLoading`, `userNameLoading`) in einer Datei.
- **`id`-Attribute bleiben seitenweit eindeutig**, auch wenn die Formulare in verschiedenen
  Dateien liegen. Vue kapselt Styles und Zustand, **nicht das DOM** — eine eigene Komponente
  schafft also keinen eigenen Namensraum für `id`. Zweimal dasselbe `id` auf einer Seite, und das
  `for` eines Labels zeigt auf das falsche Feld; dasselbe gilt für jede `aria`-Referenz, die aus
  der `id` abgeleitet wird. Beim Klicken kaum zu merken, bei Screenreadern sofort. Prüfen lässt
  sich es mit einem Klick aufs Label: Springt der Cursor ins zugehörige Feld, passt es.
- **Geteilte Feldkomponenten: Aussehen unten, Fachlichkeit oben.** Ein Rumpf (`FormField`) hält
  Label, Input, Klassen und die `aria`-Verdrahtung; darüber liegen fachliche Bausteine
  (`EmailField`, `PasswordField`, `UserNameField`), die nur die Attribute *ihres* Feldes setzen —
  Typ, `autocomplete`, Längen nach dem Backend-DTO. Der Rumpf wird nie direkt benutzt. Mehrere
  unabhängige Feldkomponenten ohne Rumpf verschieben die Verdopplung nur.
  **Für mehrzeiligen Text gibt es einen zweiten Rumpf, `FormTextArea`** — bewusst getrennt statt
  eines `multiline`-Props an `FormField`. Label, Klassen und `aria`-Verdrahtung stehen damit
  doppelt; ein Kommentar in beiden Dateien sagt, dass sie zusammen geändert werden. Kein
  `<component :is="…">` als Abkürzung: `v-model` funktioniert daran nicht wie an einem nativen Feld.
- **Attribute, die nicht auseinanderlaufen dürfen, bekommen *ein* Prop.** `purpose="new"` setzt
  an `PasswordField` `minlength`, `autocomplete` und den Hinweistext gemeinsam; drei einzelne
  Props erlaubten, zwei zu setzen und das dritte zu vergessen. **Und der Standard zeigt dorthin,
  wo ein Vergessen harmlos bleibt** — bei `purpose` ist das `'current'`, weil ein fehlendes Prop
  dann nur die Browser-Prüfung kostet, während der umgekehrte Standard Benutzer am Login
  aussperren würde.
- **Ein Hinweistext unter einem Feld wird über `aria-describedby` an den Input gebunden**, mit
  einer `id`, die aus der Feld-`id` entsteht. Loser Text daneben wird von einem Screenreader
  nicht zum Feld gelesen. Und wo eine Längenregel im Markup steht, gehört eine sichtbare
  Erklärung dazu: Sonst blockiert das Formular beim Absenden ohne Begründung.
- **Was an der Aufrufstelle fehlt, wird nicht rot.** Attribute in eine Komponente zu ziehen macht
  den Aufruf kurz — ein vergessener Import, ein vergessenes `purpose`, ein vergessenes `label`
  erzeugen keinen Fehler, sondern ein stilles Weniger. Beim Umstellen mehrerer Formulare deshalb
  **gruppenweise** vorgehen: ein Commit und ein Blick in den Browser je Gruppe.
- Komponenten-Namen **mehrteilig** (Vue-Style-Guide) — `BaseButton`, nicht `Button`.
- **`api/`-Dateien:** `httpClient.ts` (die Axios-Instanz), `interceptors.ts` (exportiert
  `setupInterceptors()`, aufgerufen aus `main.ts`), `errorMessage.ts` (`ProblemDetail` → Text
  für die Anzeige). Die Interceptors liegen **bewusst nicht** in `httpClient.ts`: Der Auth-Store
  importiert den Client, und ein Interceptor im Client müsste den Store importieren — das wäre
  ein Zirkelimport. Eine eigene Datei, die beide kennt, löst das auf.
- **Ein Store ruft einen anderen nur innerhalb einer Action auf** — `const authStore =
  useAuthStore()` im Funktionskörper, nicht auf Modulebene. Sobald sich zwei Stores
  gegenseitig importieren, werten die Module sich im Kreis aus, und je nachdem welches zuerst
  dran ist, ist das Gegenstück noch `undefined`. Im Funktionskörper wird es erst beim Aufruf
  aufgelöst.
- **Router-Meta-Felder werden typisiert** — `declare module 'vue-router'` mit einem erweiterten
  `RouteMeta`-Interface (Module Augmentation). Ohne das sind Meta-Felder vom Typ `unknown` und
  ein Tippfehler (`requiresAith`) ergibt keine Fehlermeldung, sondern eine stillschweigend
  offene Route.
- **`guestOnly` nur dort, wo eine Sitzung die Seite sinnlos macht.** Login und Registrierung ja.
  Eine Seite, die über einen Link aus einer E-Mail erreicht wird, **nein**: Wer in diesem
  Browser noch angemeldet ist, würde vom Guard weggeschickt — der Link funktionierte also genau
  dann nicht, wenn man ihn braucht. Beim Passwort-Reset trägt deshalb nur das Anfordern
  `guestOnly`, das Einlösen nicht.
- **Request-Typen nur, wenn der Body woanders entsteht als dort, wo er typisiert ist.** Baut
  eine Action ihn aus ihren eigenen typisierten Parametern (`{ password, userName }`), ist ein
  `ChangeUserNameRequest`-Interface eine zweite Kopie derselben Information — ein Tippfehler
  fiele schon an den Parametern auf. Erst wenn eine Komponente ein Objekt befüllt und
  durchreicht, verdient der Typ einen Namen.

### Stores und Daten

- **URLs mit Variablen sind Template-Literals:** `` `/api/projects/${projectId}` `` mit Backticks.
  In einfachen Anführungszeichen wird `{projectId}` nicht ersetzt — der Request geht wörtlich an
  `/api/projects/{projectId}`, ohne Compiler-Fehler.
- **Eine ID ist nie ein Array-Index.** Einträge über `findIndex((x) => x.id === id)` oder `filter`
  finden. Und `findIndex` liefert `-1`, wenn nichts passt: `array[-1] = …` legt still eine
  Eigenschaft `"-1"` an, `splice(-1, 1)` entfernt das **letzte** Element. Beim Entfernen ist
  `filter` deshalb die bessere Wahl — es kennt keinen Index und keinen Sonderfall.
- **Vor `sort()` kopieren.** `sort()` verändert das Array selbst; auf einer Store-Liste sortiert es
  die Liste für alle Ansichten um, und ein `computed`, das seine Quelle verändert, ist in Vue ein
  Fehler. `[...liste].sort(…)` oder `toSorted(…)`.
- **Listen starten als `[]`, nicht `null`.** „Nichts da“ ist eine leere Liste; Ansichten laufen ohne
  `null`-Prüfung darüber. Einzelne Objekte (`currentProject`) dürfen `null` sein.
- **Eine Action, deren Ergebnis der Aufrufer braucht, gibt `response.data` zurück** — nicht ein
  State-Feld. Der State hat oft den Typ `… | null`, die Antwort nicht.
- **Alle Stores werden an einer Stelle geleert: `clearSession`.** Jeder Weg aus der Sitzung —
  Logout, Kontolöschen, gescheiterter Refresh — endet dort. Ein neuer Store ergänzt nur diese eine
  Stelle; ein Leeren in jedem einzelnen Abmeldeweg vergisst früher oder später einen.
- **Daten, die nur bestimmte Seiten brauchen, lädt die Seite beim Öffnen** — nicht `bootstrap()`.
  `bootstrap()` läuft nur beim Neuladen, nicht nach dem Login, und jeder Request dort verlängert
  den Start. Was jede Seite braucht (das Profil für die Navbar), gehört dorthin.

### Routen und Komponenten

- **Router-Parameter sind Strings** (genauer `string | string[]`). Vor der Verwendung umwandeln und
  prüfen: `Number(route.params.projectId)` ergibt bei `/projects/abc` `NaN` —
  `Number.isInteger(…) && > 0`, und eine ungültige ID ohne Request wie „nicht gefunden“ behandeln.
- **Ein `computed` oder `ref` in einer Bedingung braucht `.value`.** `if (isValidProjectId)` prüft
  das Objekt, und jedes Objekt ist wahr — die Bedingung tut still nichts. Im Template entfällt
  `.value`, im Script nie.
- **Bei Daten mit veraltetem Stand: erst laden, dann Fehler, dann Inhalt.** In dieser Reihenfolge
  im Template geprüft, ist ein veralteter Eintrag aus dem Store nie zu sehen.
  `v-else-if="store.current"` statt `v-else`, damit TypeScript darunter weiß, dass es nicht `null`
  ist.
- **Attribute an einer Komponente fallen auf ihr äußerstes Element durch.** Eine `id` an der
  Komponente *und* an deren Wurzelelement ergibt dieselbe `id` zweimal im DOM. Die `id` gehört an
  die Komponente, die sie beschreibt.
- **Eine Komponente innerhalb einer View trägt kein Seitenlayout** (`min-h-[calc(100vh-…)]`,
  `mx-auto`, äußeres `p-4`). Das hat die View schon; doppelt ergibt es Leerflächen und Einrückung.
- **Überschriften-Ebenen gelten über Komponentengrenzen.** Eine Seite hat ein `<h1>`; eine
  eingehängte Hülle beginnt bei `<h2>`, ihre Abschnitte bei `<h3>`. Screenreader-Nutzer springen
  über Überschriften durch die Seite.
- **Eine klickbare Karte ist ein `RouterLink`**, kein `div` mit `@click`: nur ein echtes `<a>` ist
  per Tastatur erreichbar, wird als Link vorgelesen und lässt Strg+Klick zu. Keine Buttons in einem
  Link — ungültiges HTML, und ein Klick löst beides aus.
- **Anzeige-Komponenten laden nichts.** Eine Karte bekommt ihre Daten als Prop; Laden und Store-
  Zugriff gehören in die View. So ist sie überall einsetzbar und ohne Store-Mock testbar.
- **Beschriftungen für Enum-Werte über `Record<Union, string>`**, nicht über `if` oder Ternary:
  Kommt ein Wert dazu, meldet TypeScript die fehlende Beschriftung. Bei der zweiten Verwendung nach
  `utils/` ziehen (`formatMembershipRole`).
- **Ein vorbefülltes Formularfeld ist eine Kopie:** `ref(props.project.name)` liest einmal beim
  Erzeugen. Eine Verknüpfung würde die Eingabe beim Tippen überschreiben, sobald sich der Store
  ändert.
- **Ein nullbarer Wert für ein Pflicht-Modell bekommt `?? ''`:** `ref(props.project.gameSystem ?? '')`.
  Vue zeigt `null` im Feld genauso leer an wie `''` — der Unterschied existiert nur für die Typen,
  und nur der `type-check` findet ein fehlendes `?? ''`. Ein Komponententest kann es nicht.
- **Mehrzeiliger Benutzertext mit `whitespace-pre-line`.** HTML fasst Zeilenumbrüche sonst zu
  Leerzeichen zusammen, und aus Absätzen wird ein Block.
- **Optionale Werte in der Anzeige unter `v-if`**, damit ohne Wert keine leere Zeile Platz nimmt.
- **Wiederholte Store-Logik in eine interne Hilfsfunktion, die *nicht* im `return` steht**
  (`replaceProject`). So kann keine Komponente den Store an den Actions vorbei verändern.
- **`autocomplete`-Werte haben feste Bedeutungen.** `name` heißt „vollständiger Name einer Person“,
  `nickname` „eigener Spitzname“. Für ein Feld, das keinem dieser Werte entspricht (Projektname,
  Rollenname), `autocomplete="off"` — sonst schlägt der Browser Unpassendes vor.

### Dialoge und Barrierefreiheit

- **Dialoge über das native `<dialog>` mit `showModal()`**, kein eigenes Overlay mit `z-index`. Der
  Browser erledigt Top Layer, gesperrten Hintergrund, Fokus hinein und zurück und Escape. Gestaltet
  wird der Hintergrund mit `backdrop:`; `m-auto` und eine Hintergrundfarbe sind nötig, weil
  Tailwinds Reset die Browser-Stile entfernt.
- **Formular im Dialog mit `v-if`**, gesteuert über das `close`-Event — das `<dialog>` verlässt das
  DOM nie, ohne `v-if` bliebe der alte Zustand stehen. Zum Öffnen erst das `v-if` setzen, dann
  `await nextTick()`, dann `showModal()`.
- **Der Dialog bekommt einen Namen** über `aria-labelledby` auf seine Überschrift; der öffnende
  Button `aria-haspopup="dialog"`. `aria-expanded` ist für Buttons, die etwas in der Seite
  aufklappen.
- **Jeder Button in einem `<form>` ohne `type` ist ein Submit-Button.** Abbrechen und Umschalter
  brauchen `type="button"`.
- **Ein reiner Symbol-Button braucht `aria-label`**, das Symbol `aria-hidden="true"`. Ohne Label hat
  der Button für einen Screenreader keinen Namen.
- **Meldungen ohne Fokuswechsel ansagen:** `role="alert"` für Fehler (sofort, unterbricht),
  `role="status"` für Bestätigungen (nach dem Satz). Ein `status`, der per `v-if` erst eingefügt
  wird, sagen manche Screenreader nicht zuverlässig an; robust ist ein Element, das immer da ist und
  nur seinen Text wechselt.
- **Ein Bestätigungsschritt gegen Versehen:** den Namen eintippen lassen, exakter Vergleich inklusive
  Groß- und Kleinschreibung. Eine bloße Rückfrage wird irgendwann blind weggeklickt.

---

## PostgreSQL · Schema

| Element | Regel | Beispiel |
|---|---|---|
| Tabelle | snake_case, **Singular** | `resource` |
| Spalte | snake_case | `password_hash`, `created_at` |
| Primary Key | `id` | `id BIGINT PK` |
| Foreign Key (Spalte) | `<table>_id` | `project_id`, `user_id` |
| FK-Constraint | `fk_<table>_<col>` | `fk_resource_project_id` |
| Index | `idx_<table>_<col>` | `idx_resource_project_id` |
| Unique-Constraint | `uq_<table>_<col>` | `uq_membership_user_id_project_id` |
| CHECK-Constraint | `ck_<table>_<beschreibung>` | `ck_refresh_token_revoked` |
| Enum-Wert (DB) | UPPER_SNAKE als Text | `'GAME_MASTER'` |
| Flyway-Migration | `V<n>__<desc>.sql` | `V002__add_permission_table.sql` |

- **Tabellennamen Singular** — Hibernate/JPA mappt 1:1 auf Entitäten. Plural führt zu inkonsistenten Mappings.
- **Entity → Tabelle:** `User` → `user_account` (Ausnahme: `user` ist in PostgreSQL reserviert → `@Table(name = "user_account")`), `Project` → `project`, `Membership` → `membership`, `Resource` → `resource`, `Permission` → `permission`, `RefreshToken` → `refresh_token`, `PasswordResetToken` → `password_reset_token`.
- **Der Tabellenname gehört in jeden Constraint-Namen**, nicht der Spaltenname allein. Ein
  UNIQUE-Constraint erzeugt in PostgreSQL einen Index, und Indexnamen sind **schemaweit**
  eindeutig: `uq_token_hash` nimmt den Namen weg, den die nächste Tabelle mit einem
  `token_hash` bräuchte.
- **Kein eigener Index auf einer UNIQUE-Spalte** — PostgreSQL legt dafür bereits einen an.
  Ein zusätzlicher kostet Schreibleistung ohne Gewinn.
- **CHECK-Constraints beschreiben die Bedingung, nicht die Spalten.** `ck_refresh_token_revoked`
  sichert, dass `revoked_at` und `revoked_reason` nur gemeinsam gesetzt sind — der Name nennt
  das Thema, nicht die Spaltenliste, die sonst unlesbar lang würde.
- **Eine Migration, die eine Spalte nachrüstet, füllt Bestandsdaten vor dem Constraint.**
  Reihenfolge: Spalte anlegen, vorhandene Zeilen auf einen sinnvollen Wert setzen, dann den
  CHECK ergänzen. Umgekehrt scheitert die Migration an genau den Daten, die sie reparieren soll.
- **Eine ausgeführte Migration wird nie geändert.** Flyway prüft Prüfsummen und bricht beim Start
  ab. Korrekturen kommen als neue Migration (`V9__add_on_delete_rules.sql`).
- **Jeder Fremdschlüssel bekommt ein bewusstes `ON DELETE`.** Ohne Angabe blockiert PostgreSQL das
  Löschen der referenzierten Zeile — das fällt erst als 500 an einer ganz anderen Stelle auf.
  Und eine Kaskade wirkt nur, wenn **jedes** Glied der Kette kaskadiert. Wo blockierend gewollt
  ist (`resource.created_by`), steht der Grund in der Planungsdatei.
- **`ON DELETE` eines bestehenden Fremdschlüssels ändern = entfernen und neu anlegen**, in einer
  `ALTER TABLE`-Anweisung, mit unverändertem Constraint-Namen:
  `ALTER TABLE membership DROP CONSTRAINT fk_membership_user_id, ADD CONSTRAINT fk_membership_user_id FOREIGN KEY (user_id) REFERENCES user_account (id) ON DELETE CASCADE;`
- **Nullable heißt genau ein Zustand für „leer“.** Eine optionale Textspalte (`nick_name`,
  `game_system`, `description`) speichert `null`, nie `""` oder reinen Leerraum — normalisiert über
  `StringUtil.blankToNull`, beim Anlegen **und** beim Ändern. Ersatztexte für die Anzeige gehören ins
  Frontend, nicht in die Datenbank.

> **Abweichung von A11yForge (festgelegt):** Dort wurden Enum-Werte als lowercase snake_case (`'pending'`) gespeichert. Hier speichern wir sie als **UPPER_SNAKE** (`'GAME_MASTER'`), damit `@Enumerated(EnumType.STRING)` ohne `AttributeConverter` direkt passt.

---

## REST · JSON

| Element | Regel | Beispiel |
|---|---|---|
| Endpoint-Pfad | kebab-case, **Plural** | `/api/resources` |
| Pfad-Parameter | camelCase | `/api/projects/{projectId}` |
| Query-Parameter | camelCase | `?type=note&pageSize=20` |
| JSON-Property | camelCase | `"filePath": "…"` |
| Ressourcen-Verb | HTTP-Methode | `POST /api/resources`, `GET /api/resources/{id}` |
| Eigener Datensatz | `/me` statt der eigenen ID | `GET /api/users/me` |
| Teiländerung eines Feldes | `PATCH <ressource>/<feld>`, Feld in kebab-case | `PATCH /api/users/me/username`, `PATCH /api/projects/{projectId}/game-system` |
| Vorgang ohne Ressource | `<vorgang>/<schritt>` | `POST /api/auth/password-reset/request` |
| Fehlerantwort | `ProblemDetail` | `{"status": 409, "title": …, "detail": …}` |

**camelCase für JSON:** Jackson + JS erwarten beides nativ camelCase. DB bleibt snake_case, das Mapping passiert sauber im JPA-Layer.

**`/me` statt der eigenen ID:** Der Client muss seine ID nicht kennen, und der Server nimmt sie
aus dem Token statt aus dem Pfad — damit kann niemand durch Ändern der ID auf ein fremdes Konto
zielen. Gängige Praxis (GitHub, Spotify, Google). Neben einer Variable im selben Pfad ist `/me`
unproblematisch: Spring bevorzugt den festen Pfad (`/memberships/me` vor
`/memberships/{membershipId}`).

**Feldbezogene Unterpfade bei Teiländerungen.** `PATCH /api/users/me/username` und
`PATCH /api/users/me/password` statt eines gemeinsamen `PATCH /api/users/me` mit optionalen
Feldern. Gründe: Jeder Endpunkt hat eine eigene, vollständig verpflichtende Validierung statt
„irgendeines dieser Felder"; die Antworten dürfen sich unterscheiden (die Passwortänderung gibt
ein neues Token zurück, die Namensänderung das Profil); und im Log ist ablesbar, *was* geändert
wurde. Preis: mehr Endpunkte.

**Passt ein Vorgang in kein Ressourcenschema, wird er selbst zur Ressource.**
`POST /api/auth/password-reset/request` und `/confirm` statt `/forgot-password` und
`/reset-password`. Zwei Gründe: Die Pfade benennen weiterhin Dinge statt Verben, und man sieht
an der URL, dass die beiden Endpunkte zusammengehören — bei zwei unabhängigen Verben sieht man
das nicht. Dieselbe Entscheidung wäre bei einer späteren Einladung oder Verifizierung zu
treffen.

**Fehlerformat einheitlich `ProblemDetail`** (RFC 9457), zentral im `GlobalExceptionHandler`
unter `common`. Kein eigenes Fehler-DTO — sonst hätte man zwei Formate im System, weil
Framework-Fehler ohnehin `ProblemDetail` liefern. Validierungsfehler ergänzen ein
`errors`-Objekt (Feldname → Meldung) über `setProperty`.

**Fehlermeldungen nach außen generisch, im Log genau.** Eine Antwort darf nicht verraten, ob
eine E-Mail registriert ist oder ob ein Token existiert hat. Die Unterscheidung gehört ins Log.
Das gilt auch für den **Erfolg**: Wo eine Antwort verraten würde, ob eine Adresse registriert
ist, ist die Antwort für beide Fälle dieselbe — und die Meldung im Frontend bleibt genauso vage
(„falls ein Konto existiert …"), sonst hebt die Oberfläche die Vorkehrung wieder auf.

**401 und 403 sind nicht austauschbar.** 401 heißt „hol dir ein neues Token", 403 heißt „das
darfst du nicht". Die Unterscheidung ist keine Stilfrage: Der Response-Interceptor im Frontend
löst bei 401 einen Refresh aus. Ein falsch eingetipptes *aktuelles* Passwort mit 401 zu
beantworten würde also einen Refresh anstoßen, der ein Refresh-Token verbraucht, ohne dass
irgendetwas abgelaufen war. Deshalb gibt es `PasswordMismatchException` (403) getrennt von
`InvalidCredentialsException` (401).

**404 und 403 sind ebenfalls nicht austauschbar — und die Reihenfolge der Prüfung zählt.** Wer
nicht Mitglied ist, bekommt **404**, egal ob die Ressource existiert: „gibt es nicht“ und „gehört
dir nicht“ sehen exakt gleich aus, gleicher Code, gleicher Titel, Unterscheidung nur im Log. Wer
Mitglied ist, aber nicht die nötige Rolle hat, bekommt **403** — er kennt die Ressource ohnehin.
Deshalb immer erst Mitgliedschaft prüfen, dann Rolle; umgekehrt sähe ein Fremder ein 403.

**IDs im Pfad sind kein Geheimnis, Tokens schon.** Eine fortlaufende ID darf in der URL stehen,
weil die Sicherheit an der Prüfung im Service hängt, nicht an der ID. Ein `findById` ohne
Zugriffsprüfung wäre der klassische Fehler (IDOR). Geheimnisse — Tokens, Passwörter — gehören nie
in die URL: Sie landen in Server-Logs, Verlauf und Referrer. *Bewusste Ausnahme:* der
Einladungslink (`/api/invite-links/{token}`) — er ist dafür gemacht, als URL geteilt zu werden;
Begründung in der Planungsdatei, „MVP-Schritt 3“.

**Statuscodes beim Erfolg:** `POST`, das etwas anlegt → **201**; `GET`, `PATCH` mit Nutzdaten →
**200**; `DELETE` → **204** ohne Body. Eine leere Liste ist **200 mit `[]`**, kein 404.
**`PATCH` gibt die geänderte Ressource zurück**, auch wenn der Client den neuen Wert schon kennt —
alle Änderungs-Endpunkte antworten gleich.

**409 und 410 für Zustände.** **409** heißt: Die Anfrage ist erlaubt, kollidiert aber mit dem
Zustand (der Spielleiter soll aus seinem Projekt entfernt werden). Mit 403 wäre das falsch
beschrieben — er hat die Rolle ja. **410** heißt: Das gab es, es gilt nicht mehr (abgelaufener
Einladungslink) — im Unterschied zu 404, „gibt es nicht“.

**Erfolgsantworten tragen keine Meldungstexte.** Ein 204 oder ein 200 mit Nutzdaten genügt; die
Formulierung für den Benutzer gehört ins Frontend. Eine Bestätigung über einen Seitenwechsel
hinweg läuft über einen Query-Parameter (`/login?deleted=1`, `/login?reset=1`), nicht über
Store-Zustand — sie übersteht damit das Zurücksetzen des Stores.

Beispiel-Endpoints:

```
POST   /api/auth/register
POST   /api/auth/login
POST   /api/auth/refresh
POST   /api/auth/logout
POST   /api/auth/password-reset/request
POST   /api/auth/password-reset/confirm
GET    /api/users/me
PATCH  /api/users/me/username
PATCH  /api/users/me/password
DELETE /api/users/me
GET    /api/projects
POST   /api/projects
GET    /api/projects/{projectId}
PATCH  /api/projects/{projectId}/name
DELETE /api/projects/{projectId}
GET    /api/projects/{projectId}/memberships
DELETE /api/projects/{projectId}/memberships/{membershipId}
DELETE /api/projects/{projectId}/memberships/me
PATCH  /api/projects/{projectId}/memberships/{membershipId}/nickname
PATCH  /api/projects/{projectId}/memberships/me/nickname
GET    /api/projects/{projectId}/invite-link
POST   /api/projects/{projectId}/invite-link
DELETE /api/projects/{projectId}/invite-link
GET    /api/invite-links/{token}
POST   /api/invite-links/{token}/memberships
GET    /api/projects/{projectId}/resources
POST   /api/projects/{projectId}/resources
POST   /api/resources/{resourceId}/permissions
```

---

## Tests

| Element | Regel | Beispiel |
|---|---|---|
| JUnit 5 — Methode | `should<Outcome>_when<Condition>()` | `shouldDenyAccess_whenNoPermissionExists()` |
| Test-Klasse | `<ClassUnderTest>Test` | `ResourceServiceTest` |
| Integration-Test | `<…>IT` | `ResourceControllerIT` |
| Basisklasse für Tests | `Abstract<…>Test`, `public` | `AbstractIntegrationTest` |
| Vitest — describe | `describe('ResourceList', …)` | |
| Vitest — it | `it('renders only visible resources', …)` | |
| Test-Datei (FE) | `ResourceList.spec.ts` | |
| Test-Ordner (FE) | `__tests__` neben dem Getesteten | `src/api/__tests__/` |

- Test-Klassen liegen **spiegelbildlich** zum Getesteten (gleiches Package unter `src/test/java`),
  sind package-private (kein `public`).
- **Frontend-Tests** folgen derselben Idee: ein `__tests__`-Ordner direkt neben der geprüften
  Datei, nicht gesammelt unter `src/components/__tests__/` wie im `create-vue`-Beispiel.
- Test-Variable: `sut` für „system under test" (Backend).
- Mocks mit Suffix: `permissionRepositoryMock`, `resourceServiceMock`.
- **Testdaten als Konstanten** am Kopf der Klasse (`EMAIL`, `PASSWORD`, `ACCESS_TOKEN`), nicht
  als Literale verstreut. Grund: Stub und Aufruf können nicht auseinanderlaufen. Konstanten für
  Fehlerfälle tragen ihre Absicht im Wert (`WRONG_PASSWORD = "wrong-password"`), nicht nur im
  Namen.
- **Aufbau immer gleich:** erst alle `when`, dann der Aufruf, dann `verify` / `assertThat`.
- **Mocke Verhalten, nicht Daten.** Reine Datenhalter mit `new` erzeugen. `ArgumentCaptor`
  verwenden, um zu prüfen was der Code *erzeugt* hat, statt was der Mock zurückgibt.
- **Ein echter Datenhalter heißt: `@InjectMocks` fällt weg.** Mockito injiziert nur Mocks, also
  wird der Prüfling im `@BeforeEach` von Hand konstruiert — eine Zeile mehr. Der Gewinn ist
  doppelt: keine Stub-Zeilen für Getter, und ein Datenhalter, der später eine Prüfung oder einen
  berechneten Wert bekommt, bringt sie in den Test mit. Ein Mock gäbe weiter zurück, was man ihm
  gesagt hat. *Offen:* `RefreshTokenServiceTest` mockt `JwtProperties` noch — läuft, ist aber
  nicht nach dieser Regel gebaut.
- **Eine Hilfsmethode, die einen Parameter ignoriert, ist eine Falle.** `tokenWith(expiresAt,
  revokedAt)`, das intern `Instant.now()` benutzt, liefert für jeden Aufruf dasselbe Objekt und
  täuscht Abdeckung vor. Besser mehrere sprechende Helfer ohne Parameter — `activeToken()`,
  `expiredToken()`, `revokedToken(reason)` — als einer, der alles kann.
- **Ein Test, der nicht hält was sein Name sagt, ist schlechter als keiner.** Beim Schreiben
  lieber löschen als „irgendwie grün" stehen lassen: beim Lesen glaubt man sonst, der Fall sei
  abgedeckt.
- **Jeden neuen Test einmal absichtlich brechen.** Die geprüfte Bedingung im Produktionscode
  entfernen, den Test rot sehen, zurücknehmen. Grün allein heißt nur „nicht widerlegt" — erst
  das gesehene Rot beweist, dass der Test beobachtet, was draufsteht.
- **Zwei Parameter desselben Typs brauchen einen Test für die *Reihenfolge*.** Ein Vertauschen
  kompiliert, der Typ-Check schweigt, und die Folge ist keine Fehlermeldung, sondern falsche
  Daten: `changePassword(password, newPassword)` vertauscht schickt das neue Passwort als
  aktuelles, `sendPasswordReset(recipient, resetUrl)` das Token ins Empfängerfeld. Ein Test, der
  nichts anderes tut als die Argumente festzunageln, kostet fünf Zeilen und deckt den einzigen
  Fehler ab, den so ein Aufruf überhaupt machen kann.
- **Testwerte so wählen, dass falscher Code ein anderes Ergebnis liefert.** Ein Wert, der zufällig
  dem Standardfall entspricht, beweist nichts. Deshalb verschiedene Werte für `USER_ID` und
  `PROJECT_ID`, `PLAYER` statt `GAME_MASTER`, wo die Rolle aus der Membership kommen soll (eine
  fest eingebaute `GAME_MASTER`-Rolle bliebe sonst unentdeckt), ein `NEW_PROJECT_NAME`, der sich
  vom alten unterscheidet, und ein Exception-Text, der sich vom erwarteten Titel unterscheidet.
  Bei Sortierungen: ein Spielleiter, der alphabetisch zuletzt käme („Zora“), ein Nickname, der
  anders sortiert als der Benutzername, ein Umlaut („Ärni“).
- **Drei IDs desselben Typs bekommen 1, 2 und 3** (`USER_ID`, `PROJECT_ID`, `MEMBERSHIP_ID`). Bei
  gleichen Werten bliebe ein Vertauschen unsichtbar. Im Controller-Test reicht dafür ein Stub mit
  den genauen Argumenten: Vertauscht der Controller, liefert der Mock `null`, und der Test wird
  rot.
- **Private Hilfsmethoden werden durch *jede* öffentliche Methode getestet, die sie benutzt.**
  Dass `findMembershipOrThrow` funktioniert, belegt der Test von `getProject` — dass
  `renameProject` sie überhaupt aufruft, belegt er nicht. Tests prüfen Verhalten einer Methode,
  nicht ihren Code.
- **Eine `void`-Methode prüft man an ihrer Wirkung.** Dass nichts zurückkommt, garantiert der
  Compiler. Geprüft wird per `verify`, was sie ausgelöst hat — etwa `delete` mit genau dem
  geladenen Objekt.
- **Bei Fehlerfällen auch prüfen, dass *nichts* geschehen ist:** 404 und 403 jeweils mit
  `verify(…, never()).save(any())` bzw. `.delete(any())`.
- **Gleiche Fälle an verschiedenen Endpunkten bekommen den Endpunkt im Namen**, damit die Namen
  eindeutig bleiben: `…_whenNoTokenIsSentForRename()`, `…_whenUserIsNotMemberOnDelete()`.

### Backend-Tests — Werkzeuge

- **`@WebMvcTest` scannt keine `@Component`s.** Jede Bean, die der Controller oder die Kette
  braucht, muss in `@Import` oder als `@MockitoBean` stehen — auch Hilfsklassen wie
  `RefreshCookieFactory` und jeder neu dazugekommene Service. Fehlt eine, scheitert der ganze
  Kontext mit „required a bean of type … that could not be found", und zwar in *jedem* Test der
  Klasse gleichzeitig. Zwei Mal passiert, beide Male war das die ganze Ursache.
  **Standardkopf jedes Controller-Tests:** `@WebMvcTest(XController.class)`,
  `@Import({GlobalExceptionHandler.class, SecurityConfig.class, JwtAuthenticationFilter.class,
  RestAuthenticationEntryPoint.class})`, dazu `@MockitoBean` für den Service, `JwtService`,
  `JwtProperties` und `CorsProperties`. Die Klasse in `@WebMvcTest` ist der Controller, den der
  Test prüft — beim Kopieren aus einem anderen Test leicht übersehen.
- **`@WithMockUser` passt nicht zu `@AuthenticationPrincipal Long`.** Es legt einen String in
  den SecurityContext. Für einen `Long` als Principal baut man die Authentifizierung selbst:
  `request.with(authentication(new UsernamePasswordAuthenticationToken(USER_ID, null, List.of())))`.
- **`ReflectionTestUtils.setField`** gibt einer Entität im Test eine generierte ID oder einen
  `@CreatedDate`-Zeitstempel, ohne dafür Setter zu öffnen, die es im Produktionscode nicht
  geben soll.
- **`InOrder`**, wenn die *Reihenfolge* die Aussage ist — etwa dass das Passwort geprüft wird,
  bevor Tokens widerrufen werden. Ein `verify` ohne Ordnung würde auch die vertauschte Variante
  durchlassen.
- **`verify(mock, never())`** ist oft der eigentliche Beweis: Dass bei falschem Passwort das
  *neue* nicht einmal gehasht wird, zeigt, dass die Prüfung vor der Arbeit steht. Und wo nichts
  geschehen *soll* — unbekannte E-Mail beim Reset-Antrag —, besteht der Test ausschließlich
  daraus.
- **Zwei `ArgumentCaptor` zusammen prüfen eine Zusage, die keiner allein belegt.** Beim
  Reset-Antrag wird die gespeicherte Entität *und* die versendete URL abgefangen; dass der Hash
  des Tokens aus der URL dem gespeicherten entspricht, zeigt, dass die beiden Hälften
  zusammengehören — ohne dass der Test das Token kennt.
- **Bei überladenen Methoden ist ein nacktes `any()` eine Falle.** `ApplicationEventPublisher`
  hat `publishEvent(Object)` und `publishEvent(ApplicationEvent)`; bei `never().publishEvent(any())`
  schließt Java den Typparameter auf die *spezifischere* Überladung — und unser Event ist kein
  `ApplicationEvent`. Der Test prüft dann die Überladung, die der Code nie aufruft, und bleibt
  grün, obwohl veröffentlicht wird. `verifyNoInteractions(mock)` umgeht das und sagt mehr aus.
  Zu finden nur, indem man den Test einmal absichtlich bricht.
- **Ein Test, der die Methode direkt aufruft, geht am Proxy vorbei.** Ein Listener-Test belegt
  deshalb nur, *was* die Methode tut — nicht, dass `@Async` oder
  `@TransactionalEventListener` greifen. Das kann erst ein Test mit vollem Kontext.
- **Was der Produktionskonfiguration bewusst fehlt, bringt der Test selbst mit** — auf zwei
  Wegen, je nach Herkunft des Werts. Umgebungsvariablen über die Surefire-Konfiguration, nicht
  über eine Test-`application.properties`. Properties, die nur im Profil `local` stehen, über
  `@SpringBootTest(properties = …)` an der Testklasse: Ein Test ohne aktives Profil sieht die
  Profildatei nicht. Begründung und Diagnose: Planungsdatei, Abschnitt CI.
- **`*Test` läuft in Surefire, `*IT` in Failsafe** — `mvnw test` nur die schnellen, `mvnw verify`
  beide. Failsafe braucht **beide** Goals (`integration-test` *und* `verify`); mit nur dem ersten
  bleibt die Pipeline grün über roten Tests.
- **Alle Integrationstests teilen *eine* Konfiguration**, und die steht in der Basisklasse.
  Spring hält einen Kontext pro unterschiedlicher Testkonfiguration, und an jedem Kontext hängt
  ein eigener Datenbank-Container: Eine zusätzliche Property oder ein `@MockitoBean` in einer
  Unterklasse verdoppelt die Startzeit der ganzen Suite. Auch ein Mock, den nur *ein* Test
  braucht, gehört deshalb nach oben.
- **Aufgeräumt wird vor dem Test, mit `TRUNCATE <wurzeltabelle> CASCADE`.** `@Transactional` am
  Test hilft bei `RANDOM_PORT` nicht: Der Server läuft in einem eigenen Thread mit eigener
  Verbindung, außerhalb der Transaktion des Tests. Vor und nicht nach dem Test, damit ein
  gescheiterter Test seine Zeilen zum Nachsehen stehen lässt. **Jede Wurzeltabelle muss in der
  Liste stehen:** `CASCADE` folgt nur Fremdschlüsseln, die *auf* eine genannte Tabelle zeigen.
  Eine Tabelle ohne Fremdschlüssel dorthin (`project` gegenüber `user_account`) bleibt sonst
  stehen, und ihre Zeilen tauchen im nächsten Test wieder auf. Heute:
  `TRUNCATE user_account, project CASCADE`.
- **`RANDOM_PORT` statt `MockMvc`, wenn die Servlet-Ebene Teil der Aussage ist.** Filter-
  Registrierung, Reihenfolge der Kette, Cookie-Verhalten eines echten Containers — das sieht
  `MockMvc` nicht. Sonst ist `MockMvc` schneller und genügt.
- **Antworten auf dem Draht prüfen, nicht über das Produktions-DTO.** Ein Test, der mit derselben
  Klasse deserialisiert, mit der der Server serialisiert, merkt ein umbenanntes JSON-Feld nicht —
  beide Seiten wären sich einig. Request-Bodies als `Map`, Antworten als Text oder als kleiner
  Record, der nur die gebrauchte Form beschreibt.
- **Fehlerantworten ohne `instance` vergleichen.** Spring trägt in jedes `ProblemDetail` den
  aufgerufenen Pfad ein. Wer zwei Antworten auf verschiedene URLs als gleich belegen will,
  vergleicht ein Record aus `status`, `title` und `detail`.
- **Vor einer Lösch- oder Kaskadenprüfung erst die Zeilen zählen.** Ohne diese Vorbedingung ist
  „danach 0“ auch grün, wenn die Zeilen nie da waren — der Test behauptete „gelöscht“, wo „war
  nie da“ gilt.
- **Nach einer abgelehnten Änderung den gespeicherten Zustand prüfen**, nicht nur den Status. Ein
  403, nach dem trotzdem gespeichert wurde, wäre der schlimmste Fall, und der Status allein zeigt
  ihn nicht.
- **Für Asynchrones `verify(mock, timeout(…))`.** Ein gewöhnliches `verify` scheitert, weil der
  Aufruf noch nicht passiert ist, wenn die Antwort da ist. Das Warten *ist* der Nachweis, dass
  die Arbeit auf einem anderen Thread gelandet ist.
- **Bei einer Grenze den Grenzwert prüfen, nicht einen beliebigen Falschwert.** 43 Zeichen gegen
  44 belegt, dass die Grenze dort liegt; „viel zu kurz" wäre auch grün, wenn sie bei 32 läge.
- **Validierung: ein Test je Endpunkt, nicht je Feld — aber mit dem Meldungstext.** Geprüft
  wird, *dass die Annotation dran ist*; dass Bean Validation funktioniert, ist nicht unsere
  Zusage. Der Text gehört trotzdem in die Zusicherung: Fehlt an der Annotation das `message`,
  liefert Hibernate Validator die Meldung in der Sprache des Aufrufers, und ein Test auf
  `.exists()` würde das nie bemerken. Dazu gehört ein `verify(service, never())` — eine
  Validierung, die den Service trotzdem erreicht, ist keine.
- **„Leer" und „falsch" sind zwei Testfälle mit zwei Meldungen.** `@Email` und `@Size` prüfen
  nur, was da *ist*; ein leerer String fällt deshalb durch `@NotBlank`, nicht durch sie.
- **Bei `@ConfigurationProperties`-Validierung steht der Feldname in der *Ursache*.** Die oberste
  Meldung nennt nur den Präfix — also `getFailure().rootCause()` statt `getFailure()`. Und die
  Standard-Meldung einer Constraint-Annotation folgt der JVM-Sprache: Prüfe entweder nicht
  übersetzten Text (`on field 'secret'`) oder den eigenen `message`-Wert.
- **Ein ungestubbter Mock liefert `null`, leere Listen und leere `Optional`s.** Gibt der Code mit
  dem Rückgabewert von `save` weiter, braucht der Test ein `when(…save(any())).thenReturn(…)`,
  sonst endet er in einer `NullPointerException`. Umgekehrt schadet ein Stub, der nie benutzt
  wird (etwa im 400-Test, wo die Validierung vorher greift): Er erweckt den falschen Eindruck,
  der Service sei beteiligt. Wird die Antwort aus dem gespeicherten Objekt gebaut, gibt
  `thenAnswer(inv -> inv.getArgument(0))` genau das zurück, was gespeichert werden sollte.
- **Zwei `thenReturn` hintereinander heißen „erster Aufruf, zweiter Aufruf“**, nicht „ersetze“.
  Wird die Methode nur einmal aufgerufen, gilt nur der erste Wert.
- **`void`-Methoden werfen im Mock über `doThrow(…).when(mock).methode(…)`.** `when(…).thenThrow`
  braucht einen Rückgabewert und kompiliert bei `void` nicht.
- **Prüfungen eines *anderen* Services werden gestubbt, eigene nicht.** Der `ProjectServiceTest`
  stubbt `findMembershipOrThrow` und `requireGameMaster` des `MembershipService`. Im
  `MembershipServiceTest` gehören sie zum Prüfling selbst — dort stubbt man das Repository
  dahinter.
- **Ein Controller-Test kann nicht unterscheiden, *warum* der Service wirft.** „Projekt fehlt“ und
  „Projekt gehört einem anderen“ sind dort derselbe Test: Der Mock wirft
  `ProjectNotFoundException`. Die Unterscheidung gehört in den Service-Test, die Gleichheit von
  außen in den Integrationstest.
- **IDs ohne Datenbank:** ein echtes Objekt mit `new` bauen, die ID per `ReflectionTestUtils`
  setzen und den Mock dieses Objekt bei `save`/`findById` zurückgeben lassen. Kein Setter für die
  ID im Produktionscode, und keine gemockte Entity — die ist ein Datenhalter.

### Frontend-Tests — Werkzeuge

- **Mocke so weit unten, wie das geprüfte Verhalten reicht.** Zwei Ebenen stehen zur Wahl:
  - **Axios-Adapter ersetzen** (`client.defaults.adapter = …`), wenn der Prüfling *in* der
    Axios-Kette liegt — die Interceptors laufen dann darum herum und werden mitgeprüft.
    Wichtig: Ein selbstgeschriebener Adapter muss bei Fehlerstatus **werfen**. Das Auswerten von
    `validateStatus` machen nur die eingebauten Adapter; eine zurückgegebene 401 landet sonst im
    Erfolgszweig.
  - **Modul ersetzen** (`vi.mock('@/api/httpClient', …)`), wenn der Prüfling *über* Axios liegt
    — Stores, Komponenten. Was Axios unterwegs tut, ist dort nicht Teil der Aussage, und ein
    Mock mit vier `vi.fn()` ist weniger Maschinerie, die mit rot werden kann.
- **`vi.fn()` braucht einen Typparameter**, sonst meldet es der Lint-Durchlauf.
  `vi.fn<typeof client.get>()` ist eine reine Typabfrage und damit nicht zirkulär.
- **Gemockte Module brauchen `vi.hoisted`.** Vitest zieht jeden `vi.mock`-Aufruf an den
  Dateianfang, noch vor die Imports. Eine gewöhnliche `const`-Variable ist dort noch nicht
  deklariert; `vi.hoisted` wandert mit nach oben. Der Schlüssel in der Mock-Fabrik heißt
  `default` für einen Default-Export (`httpClient`) und sonst wie der benannte Export
  (`useRouter`).
- **`toThrow` braucht ein Argument.** Ohne besteht der Test auch, wenn irgendwo anders ein
  `TypeError` auftritt. Also dem abgewiesenen Promise eine Botschaft geben und sie prüfen.
- **Modul-Singletons im `beforeEach` zurücksetzen.** `client` lebt einmal pro Testlauf:
  `client.interceptors.request.clear()` und `.response.clear()`, sonst stapelt jeder Test einen
  weiteren Interceptor obendrauf. Ebenso `setActivePinia(createPinia())` — ohne laufende
  Vue-App gibt es keine Pinia-Instanz.
- **Komponententest: Pinia zweimal bereitstellen** — *aber nur, wenn der echte Store läuft.*
  `setActivePinia(pinia)` für die Aufrufe des Tests selbst, `mount(X, { global: { plugins:
  [pinia] } })` für die Komponente, die ihren Store über Vues Injection bekommt. Dieselbe
  Instanz, zwei Zugänge — sonst prüft der Test an einem zweiten, leeren Store.
  **Wird das Store-Modul selbst per `vi.mock` ersetzt, entfällt beides:** Es gibt dann keine
  Store-Instanz, die eine Pinia bräuchte. Das ist der richtige Schnitt für einen
  Komponententest, dessen Aussage „was tut die Komponente bei erfüllter oder abgewiesener
  Action" lautet — was der Store über Axios tut, hat sein eigener Test. Hilfsfunktionen wie
  `extractErrorMessage` bleiben dabei **echt**, damit der Standardtext der Komponente
  mitgeprüft wird.
- **`flushPromises()` nach jedem ausgelösten Event**, das eine `async`-Funktion anstößt. Der
  Test ist schneller als das `await`; ohne diese Zeile prüft man einen Zustand, der noch nicht
  eingetreten ist. Häufigster Grund für scheinbar grundlos rote Tests.
- **Nach einer Interaktion das Element neu abfragen**, statt eine Referenz aus der Zeile davor
  weiterzubenutzen. `wrapper.get('input')` nach jedem Klick kostet nichts und macht die Aussage
  unabhängig davon, ob Vue dasselbe DOM-Element patcht oder ein neues erzeugt.
- **Bei einer Verzweigung immer beide Seiten prüfen.** Ein Test, der nur `purpose="new"`
  kontrolliert, ist auch grün, wenn das Prop überhaupt nicht ausgewertet wird. Erst der zweite
  Test — dieselben Attribute müssen *fehlen* — belegt, dass die Bedingung wirkt.
- **Ein Modell, das über zwei Komponenten läuft, wird einmal durchgemessen.** Bei einem
  fachlichen Feld über einem gemeinsamen Rumpf geht `update:modelValue` durch zwei `defineModel`
  hindurch; bricht die Durchreiche, nimmt das Feld Eingaben an und das Formular schickt einen
  leeren String — ohne Fehlermeldung irgendwo.
- **`setValue` statt `element.value = …`** — es löst zusätzlich das Event aus, das `v-model`
  braucht.
- **jsdom erzwingt `required` und `minlength` nicht** bei einem direkt ausgelösten
  Submit-Event. HTML-Validierung lässt sich damit nicht prüfen; verbindlich ist ohnehin die
  Bean-Validation im Backend, die ihren eigenen Test hat.
- **jsdom sendet ein Formular beim Klick auf einen Button nicht ab.** Ein Test „Abbrechen legt
  nichts an“ per Klick bleibt deshalb grün, auch ohne `type="button"`. **Was jsdom nicht
  nachbildet, prüft man an der Ursache:** `expect(button.attributes('type')).toBe('button')`.
- **`toEqual` vergleicht bei Arrays nur die nummerierten Einträge.** Eine versehentlich angelegte
  Eigenschaft `"-1"` übersieht es; `expect(Object.keys(liste)).toEqual(['0'])` sieht sie.
- **Testwerte, die nirgends sonst vorkommen**, wo der Code einen Rückgabewert weiterreichen soll:
  Gibt der Mock das neue Projekt mit ID 99 zurück, fällt eine Weiterleitung auf eine andere ID auf.
- **Eine Gegenprobe kann an einer zweiten Absicherung abprallen.** Wird der Test trotz Sabotage
  nicht rot, erst prüfen, ob eine andere Stelle denselben Fehler abfängt (etwa ein `v-else-if` im
  Template), bevor man dem Test misstraut — und die Sabotage dann an *allen* schützenden Stellen
  ansetzen. Bleibt er auch dann grün, misst er nicht, was sein Name sagt.
- **Mock-Funktionen für Store-Actions mit Signatur typisieren**, etwa
  `vi.fn<(projectId: number) => Promise<void>>()`. Ohne Typparameter meldet es der Lint-Durchlauf,
  und `mockResolvedValue` prüft dann den Rückgabetyp mit.
- **Der Store-Mock enthält nur die Action, die die Komponente aufrufen soll.** Ruft sie aus einem
  Kopierfehler eine andere auf, existiert die im Mock nicht, und der Test wird rot.
- **Testobjekte vom Typ einer Antwort brauchen alle Felder**, auch die nullbaren
  (`gameSystem: null`). Vitest prüft keine Typen — fehlende Felder fallen erst `npm run type-check`
  auf.
- **Manches kann nur der `type-check` absichern.** Wo sich ein Fehler nur im Typ zeigt (ein
  fehlendes `?? ''`), bleibt jeder Test grün. Deshalb gehört `type-check` in die CI.

---

## Git · Branches · Commits

| Branch-Typ | Format | Beispiel |
|---|---|---|
| Feature | `feature/<desc>` | `feature/resource-permissions` |
| Bugfix | `fix/<desc>` | `fix/jwt-refresh` |
| Chore | `chore/<desc>` | `chore/flyway-baseline` |
| Refactor | `refactor/<desc>` | `refactor/extract-auth-service` |
| Docs | `docs/<desc>` | `docs/naming-conventions` |

**Regel zur Reihenfolge:** Alles, was für *alle* Zweige gelten soll — Ignore-Regeln,
Formatierungs- und Editor-Konfiguration — gehört auf `main`, **bevor** abgezweigt wird. Sonst
erbt ein später abzweigender Branch die Regel nicht. Dasselbe gilt für Änderungen, die nicht zum
aktuellen Feature gehören (etwa Testumbenennungen in einem bereits gemergten Bereich).

**Conventional Commits** — `<type>(<scope>): <description>`

| Typ | Beispiel |
|---|---|
| Feature | `feat(resource): add file upload endpoint` |
| Bugfix | `fix(auth): handle expired jwt on refresh` |
| Refactor | `refactor(permission): extract grant logic` |
| Docs | `docs(readme): document local docker setup` |
| Test | `test(permission): cover whitelist denial path` |
| Chore | `chore(config): split gitignore into root and backend` |
| CI | `ci(github): run backend and frontend jobs on pull requests` |

`chore` deckt alles ab, was weder Feature noch Bugfix ist: Build-Konfiguration, Abhängigkeiten,
Ignore-Regeln, Werkzeug-Einstellungen. (Der Branch-Typ `chore/` gab es von Anfang an, der
Commit-Typ fehlte.) `ci` ist davon abgegrenzt und gilt nur für die Pipeline selbst — Workflows,
Caches, Jobs.

**Betreffzeile kurz halten**, höchstens eine knappe Zeile Rumpf dahinter. Was die Entscheidung
*begründet*, gehört in die Planungsdatei, nicht in eine Commit-Nachricht, die niemand wieder
liest. Keine Attributionszeilen.

**Merge über einen Merge-Commit**, nicht Squash: Die Commits einer Branch erzählen die
Reihenfolge der Arbeit — Backend, Tests, Frontend, Aufteilung —, und genau das ist der Teil, den
man sich später ansieht. Squash lohnt bei Branches aus vielen „fix typo"-Commits; die gibt es
hier nicht.

Gültige Scopes: `auth`, `user`, `project`, `membership`, `resource`, `permission`, `security`, `email`, `settings`, `home`, `config`, `github`, `ui`, `frontend`, `theme`, `db`.

**`frontend` nur für Querschnittliches**, das keinem Bereich zuzuordnen ist — ein
Prettier-Durchlauf über mehrere Ordner, ein Werkzeug-Wechsel. Betrifft eine Änderung einen
Bereich, trägt sie dessen Scope.

**`ui` vs. Feature-Scope:** Was zu einem Anwendungsfall gehört, trägt dessen Scope — ein
Login-Formular ist `auth`, nicht `ui`. `ui` ist für anwendungsweite Oberfläche ohne fachliche
Zugehörigkeit: Layout, Navigation, `App.vue`, geteilte Formularbausteine.

---

*handout-manager · Naming Conventions · v1.5*
