<h1 align="center">OpenAoimi</h1>

<p align="center">一个基于 Kotlin 与 Jetpack Compose 开发的 Android 音乐播放器</p>

<p align="center">
  <img src="https://img.shields.io/badge/Kotlin-2.4.10-7F52FF?logo=kotlin&logoColor=white" alt="Kotlin">
  <img src="https://img.shields.io/badge/Compose-BOM%202025.08-4285F4?logo=jetpackcompose&logoColor=white" alt="Jetpack Compose">
  <img src="https://img.shields.io/badge/Android-API%2028%2B-3DDC84?logo=android&logoColor=white" alt="Android">
  <img src="https://img.shields.io/badge/Media3-1.5.1-FF6F00" alt="Media3">
</p>

<p align="center">
  <a href="README.md">English</a> | <b>简体中文</b>
</p>

## 预览

<table align="center">
  <tr>
    <td align="center"><img src="doc/images/home.jpg" width="230" alt="首页"><br><sub>首页推荐</sub></td>
    <td align="center"><img src="doc/images/player.jpg" width="230" alt="播放页"><br><sub>播放页</sub></td>
  </tr>
  <tr>
    <td align="center"><img src="doc/images/lyrics.jpg" width="230" alt="歌词"><br><sub>歌词</sub></td>
    <td align="center"><img src="doc/images/playlists.jpg" width="230" alt="歌单"><br><sub>歌单</sub></td>
  </tr>
</table>

## 说明

OpenAoimi 是一款面向 Android 的音乐播放器。UI 完全使用 Jetpack Compose 与 Material 3 构建，播放基于 Media3 ExoPlayer。

## 技术栈

| Layer | Technology |
| --- | --- |
| Language | Kotlin 2.4 |
| UI | Jetpack Compose, Material 3, COUI, Salt UI |
| Playback | AndroidX Media3 ExoPlayer 1.5.1 |
| Image loading | Coil 3 |
| Persistence | SQLite, SharedPreferences |
| Build | AGP 9.3, Gradle 9.8, JDK 17 |
| Min / target SDK | 28 / 33 |
