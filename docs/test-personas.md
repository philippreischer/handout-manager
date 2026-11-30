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

## Spieler (ohne Projekte)

| ID | Name | E-Mail |
|---|---|---|
| 4 | Ben | `player.ben@example.com` |
| 5 | Chris | `player.chris@example.com` |
| 6 | Dana | `player.dana@example.com` |
| 7 | Emil | `player.emil@example.com` |
| 8 | Fiona | `player.fiona@example.com` |
| 9 | Georg | `player.georg@example.com` |
| 10 | Hanna | `player.hanna@example.com` |
| 11 | Ivo | `player.ivo@example.com` |
| 12 | Julia | `player.julia@example.com` |

## Projekte

| ID | Name | Spielleiter | Spielsystem | Nickname des SL | Besonderheit |
|---|---|---|---|---|---|
| 1 | Curse of Strahd | Anna | D&D 5e | Madam Eva | Beschreibung mit Absätzen |
| 2 | Masks of Nyarlathotep | Anna | Call of Cthulhu 7e | — | ohne Nickname |
| 3 | Neon Nights | Anna | Shadowrun 6e | Mr. Johnson | ohne Beschreibung |
| 4 | Tomb of Annihilation | Bernd | D&D 5e | — | ohne Nickname |
| 5 | Die Phileasson-Saga | Bernd | Das Schwarze Auge 5 | Der Erzähler | Umlaute in Nickname und Beschreibung (Kodierungsprobe) |
| 6 | Friday Oneshot | Clara | — | — | ohne Spielsystem, Beschreibung und Nickname |

## Wofür welche Persona

- **Anna** — mehrere Projekte, für die Übersicht.
- **Bernd** — zweiter Spielleiter, um Zugriff auf fremde Projekte zu prüfen (404).
- **Clara** — Projekt ohne optionale Felder, um die `null`-Fälle im Frontend zu sehen.
- **Spieler** — stehen fürs Einladen bereit (MVP-Schritt 3). Sobald der Beitritt per Link fertig
  ist, holt das Skript sie über echte Einladungslinks in die Projekte.

## Personas ändern

Personas und Projekte stehen als Listen oben in `scripts/seed-local.ps1`. Wer sie ändert, passt
diese Datei mit an — sonst stimmen IDs und Tabellen nicht mehr.
