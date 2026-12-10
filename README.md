<h1 align="center">OpenAoimi</h1>

<p align="center">A modern Android music player built with Kotlin and Jetpack Compose.</p>

<p align="center">
  <img src="https://img.shields.io/badge/Kotlin-2.4.10-7F52FF?logo=kotlin&logoColor=white" alt="Kotlin">
  <img src="https://img.shields.io/badge/Compose-BOM%202025.08-4285F4?logo=jetpackcompose&logoColor=white" alt="Jetpack Compose">
  <img src="https://img.shields.io/badge/Android-API%2028%2B-3DDC84?logo=android&logoColor=white" alt="Android">
  <img src="https://img.shields.io/badge/Media3-1.5.1-FF6F00" alt="Media3">
</p>

<p align="center">
  <b>English</b> | <a href="README.zh-CN.md">简体中文</a>
</p>

## Preview

<table align="center">
  <tr>
    <td align="center"><img src="doc/images/home.jpg" width="230" alt="Home"><br><sub>Home</sub></td>
    <td align="center"><img src="doc/images/player.jpg" width="230" alt="Player"><br><sub>Player</sub></td>
  </tr>
  <tr>
    <td align="center"><img src="doc/images/lyrics.jpg" width="230" alt="Lyrics"><br><sub>Lyrics</sub></td>
    <td align="center"><img src="doc/images/playlists.jpg" width="230" alt="Playlists"><br><sub>Playlists</sub></td>
  </tr>
</table>

## Overview

OpenAoimi is an Android music player built entirely with Jetpack Compose and Material 3. Playback
runs on Media3 ExoPlayer.

## Tech stack

| Layer | Technology |
| --- | --- |
| Language | Kotlin 2.4 |
| UI | Jetpack Compose, Material 3, COUI, Salt UI |
| Playback | AndroidX Media3 ExoPlayer 1.5.1 |
| Image loading | Coil 3 |
| Persistence | SQLite, SharedPreferences |
| Build | AGP 9.3, Gradle 9.8, JDK 17 |
| Min / target SDK | 28 / 33 |
