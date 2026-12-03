# ShinobiMate privacy policy (DRAFT — have a lawyer review before publishing)

ShinobiMate is a desktop app. It works offline and does not require an account.

## What stays on your computer

Everything by default: settings, characters, custom messages, progress, care data, chat memories,
reminders and logs are stored in `%LOCALAPPDATA%\ShinobiMate` on Windows.

ShinobiMate checks some local information only to behave politely, and never sends it anywhere:

- whether a fullscreen app, presentation or meeting is active (to hide companions);
- whether the microphone is in use (Windows privacy registry, to detect calls);
- battery status (to save power);
- the **name** of the program in the foreground (for example `code.exe`), only if you turn on
  "context comments". Window titles, contents, URLs and keystrokes are never read.

## What can leave your computer (only if you turn it on)

| Feature | What is sent | To whom | When |
|---|---|---|---|
| AI chat with Claude | Your chat messages, the companion's persona and the facts you allowed it to remember | Anthropic (api.anthropic.com), using your own API key | Only when you press Send |
| AI chat with another server | The same | The server address you entered | Only when you press Send |
| AI chat with Ollama | Nothing | Stays on your PC | — |
| Streamer mode | Nothing is sent; ShinobiMate reads public chat of the Twitch channel you enter, anonymously | Twitch | While connected |
| Update check | A request for the release information file | The publisher's release URL | When you press "Check for updates" |

Your API key is stored encrypted with Windows DPAPI (tied to your Windows account).
You can erase chat memories and the key at any time from the chat settings.

## Contact

[Publisher name and contact address]
