# Testpersonas (lokal)

> **Nur für die lokale Entwicklung.** Das Skript leert die lokale Datenbank vollständig.
> Niemals gegen eine echte Umgebung ausführen.

## Zurücksetzen und neu befüllen

Voraussetzungen: Docker-Container `handout_manager_db` läuft, Backend läuft auf `http://localhost:8080`.

```powershell
powershell -ExecutionPolicy Bypass -File scripts/seed-local.ps1
```

Danach ist eine offene Sitzung im Browser ungültig (die Refresh-Tokens werden mitgelöscht) —
neu einloggen.

**Passwort für alle:** `pass1234`

## Spielleiter

| ID | Name | E-Mail | Projekte |
|---|---|---|---|
| 1 | Anna | `gm.anna@example.com` | 1, 2, 3 |
| 2 | Bernd | `gm.bernd@example.com` | 4, 5 |
| 3 | Clara | `gm.clara@example.com` | 6 |

## Spieler

Alle Spieler außer Julia treten über einen **echten Einladungslink** bei, den das Skript für den
Spielleiter erzeugt — derselbe Weg wie in der Anwendung.

| ID | Name | E-Mail | Projekte (Nickname) |
|---|---|---|---|
| 4 | Ben | `player.ben@example.com` | 1 („Van Richten“), 3 („Ghost“) |
| 5 | Chris | `player.chris@example.com` | 1 |
| 6 | Dana | `player.dana@example.com` | 1 („Ireena“) |
| 7 | Emil | `player.emil@example.com` | 1 („Ärni“) |
| 8 | Fiona | `player.fiona@example.com` | 2, 5 („Tjorne“) |
| 9 | Georg | `player.georg@example.com` | 2, 5 |
| 10 | Hanna | `player.hanna@example.com` | 4 („Artus“) |
| 11 | Ivo | `player.ivo@example.com` | 4 |
| 12 | Julia | `player.julia@example.com` | — |

## Projekte

| ID | Name | Spielleiter | Spielsystem | Nickname des SL | Besonderheit |
|---|---|---|---|---|---|
| 1 | Curse of Strahd | Anna | D&D 5e | Madam Eva | Beschreibung mit Absätzen |
| 2 | Masks of Nyarlathotep | Anna | Call of Cthulhu 7e | — | ohne Nickname |
| 3 | Neon Nights | Anna | Shadowrun 6e | Mr. Johnson | ohne Beschreibung |
| 4 | Tomb of Annihilation | Bernd | D&D 5e | — | ohne Nickname |
| 5 | Die Phileasson-Saga | Bernd | Das Schwarze Auge 5 | Der Erzähler | Umlaute in Nickname und Beschreibung (Kodierungsprobe) |
| 6 | Friday Oneshot | Clara | — | — | ohne Spielsystem, Beschreibung, Nickname, Mitglieder und Link |

## Mitglieder und Einladungslinks

| Projekt | Spieler (Nickname) | Einladungslink |
|---|---|---|
| 1 Curse of Strahd | Ben („Van Richten“), Chris, Dana („Ireena“), Emil („Ärni“) | aktiv |
| 2 Masks of Nyarlathotep | Fiona, Georg | aktiv |
| 3 Neon Nights | Ben („Ghost“) | aktiv |
| 4 Tomb of Annihilation | Hanna („Artus“), Ivo | aktiv |
| 5 Die Phileasson-Saga | Fiona („Tjorne“), Georg | aktiv |
| 6 Friday Oneshot | — | keiner |

Die Links gelten 7 Tage ab dem Lauf des Skripts. Den Link eines Projekts holt sich der
Spielleiter mit `GET /api/projects/{id}/invite-link`; das Skript gibt die Tokens bewusst nicht aus.

**Erwartete Reihenfolge in Projekt 1** (`GET /api/projects/1/memberships`): Anna („Madam Eva“),
dann Ärni, Chris, Ireena, Van Richten. Nach Benutzernamen wäre es Ben, Chris, Dana, Emil — die
Belegung ist so gewählt, dass beide Reihenfolgen verschieden sind und der Umlaut beim A landet.

## Wofür welche Persona

- **Anna** — mehrere Projekte, für die Übersicht.
- **Bernd** — zweiter Spielleiter, um Zugriff auf fremde Projekte zu prüfen (404).
- **Clara** — Projekt ohne optionale Felder, um die `null`-Fälle im Frontend zu sehen.
- **Ben** — Spieler in zwei Projekten mit verschiedenen Nicknames.
- **Fiona** — Spielerin bei zwei verschiedenen Spielleitern.
- **Chris, Ivo, Georg** — Spieler ohne Nickname: Anzeige fällt auf den Benutzernamen zurück.
- **Emil („Ärni“)** — Umlaut im Nickname, prüft die Sortierung mit dem `Collator`.
- **Julia** — in keinem Projekt. Zum Ausprobieren des Beitritts von Hand: Link als Spielleiter
  holen, als Julia beitreten — bis das Frontend steht über Postman, danach über `/join/{token}`.

## Personas ändern

Personas, Projekte und Beitritte stehen als Listen oben in `scripts/seed-local.ps1`
(`$GameMasters` mit `Projects`, `$Players` mit `Joins`). Wer sie ändert, passt
diese Datei mit an — sonst stimmen IDs und Tabellen nicht mehr.
