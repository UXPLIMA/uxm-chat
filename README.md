<p align="center">
  <img src="docs/images/banner.jpg" alt="uxmChat: chat for one server or a whole network" width="100%">
</p>

<p align="center">
  <a href="https://github.com/UXPLIMA/uxm-chat/releases/latest"><img alt="Release" src="https://img.shields.io/badge/dynamic/json?url=https%3A%2F%2Fraw.githubusercontent.com%2FUXPLIMA%2Fuxm-chat%2Fmain%2F.release-please-manifest.json&query=%24%5B%27.%27%5D&label=release&prefix=v&color=4c9a2a"></a>
  <a href="https://github.com/UXPLIMA/uxm-chat/actions/workflows/ci.yml"><img alt="CI" src="https://github.com/UXPLIMA/uxm-chat/actions/workflows/ci.yml/badge.svg"></a>
  <img alt="Paper | Folia | Velocity" src="https://img.shields.io/badge/Paper%20%7C%20Folia%20%7C%20Velocity-26.2%2B-62b47a">
  <img alt="GPL-3.0" src="https://img.shields.io/badge/license-GPL--3.0-blue">
</p>

**uxmChat** is chat for one Paper server or a whole Velocity network: channels, formats, private messages,
friends and mail, filters, tags and chat colours, staff tools, announcements, chat games, and a Discord add-on.
Every format, channel, window and message is a plain file, and every line a player reads is translated.

One jar, nothing else required. Vault, PlaceholderAPI, LuckPerms, Geyser and Floodgate are used when present,
and a mute from uxmEssentials or LiteBans keeps a player quiet here too.

**[Download](https://github.com/UXPLIMA/uxm-chat/releases/latest)** ·
**[Manual](https://docs.uxplima.com/minecraft/plugins/uxmchat)** ·
**[Report a bug](https://github.com/UXPLIMA/uxm-chat/issues)**

## What it does

### Channels and formats

<img src="docs/images/chat.jpg" alt="Chat in game: each line with its tag, name colour and channel" width="100%">

Global, local, staff and any channel you add, each with its own format, range, permission and slow mode.
A line draws the player's tag, name and chat colour, mentions ping the player they name, emoji and item
tokens expand, and every part of a line can carry hover text and a click.

### Tags and chat colours

<img src="docs/images/tags.jpg" alt="The tags window: categories of tags, each with its rarity and price" width="100%">

`/tags` and `/chatcolor` open windows where a player picks a tag and a colour, bought with a currency or
granted by permission. Gradients, rarities and effects when a tag is chosen are all in the files, and
`/chateditor` adds tags and channels from in game.

### Friends, messages and mail

`/msg` and `/reply` across the network, `/friend` with requests and a friends window, `/mail` for players who
are offline, and `/ignore` for the ones nobody wants to hear.

### Keeping it clean

Filters for swear words in every shipped language, links, spam, caps and repeated lines, with an infraction
ladder that warns, mutes and kicks. Automatic replies answer common questions, staff can lock or clear the
chat and delete a single line, and an optional review by a language model flags what the word lists miss.

### Announcements and games

Announcement bundles in chat, title, action bar or boss bar, on a timer or at random, with conditions per line.
Chat games ask a trivia question, a word to unscramble, a sum, a blank to fill or a word to type first, and pay the
fastest answer.

### A network

On Velocity, `uxmChat-Velocity` carries channels, private messages, friends and join lines between servers
through the proxy or Redis. `uxmChat-Discord` bridges channels to Discord with webhooks and a bot.

## Install

Download `uxmChat-<version>.jar` from the [latest release](https://github.com/UXPLIMA/uxm-chat/releases/latest),
check it against `SHA256SUMS`, put it in `plugins/` and start the server. Paper or Folia 26.2 or later, Java 25.
On a network, also put `uxmChat-Velocity-<version>.jar` on the proxy; for Discord, put
`uxmChat-Discord-<version>.jar` beside the plugin. More in [the manual](https://docs.uxplima.com/minecraft/plugins/uxmchat).

## Build

```sh
./gradlew build       # format check, static analysis, tests, the jars and their check
./gradlew runServer   # a local Paper server with the plugin
```

More in [docs/README.md](docs/README.md). Every picture on this page was taken in game on a test server.

By [UXPLIMA](https://github.com/UXPLIMA) · GPL-3.0, the `api` module MIT
