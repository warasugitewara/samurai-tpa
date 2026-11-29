<div align="center">

# ⚔️ SamuraiTPA

**代償つきの TPA を追加する、サーバー専用の Forge MOD**

身内サーバー **SamuraiCraft** 向けに作った TPA ユーティリティです。

[![Minecraft](https://img.shields.io/badge/Minecraft-1.20.1-62B47A)](https://www.minecraft.net/)
[![Forge](https://img.shields.io/badge/Forge-47.4.28-DFA86A)](https://files.minecraftforge.net/)
[![Java](https://img.shields.io/badge/Java-17-ED8B00)](https://adoptium.net/)
[![Side](https://img.shields.io/badge/side-server--only-4B8BBE)](#-導入)
[![License: MIT](https://img.shields.io/badge/license-MIT-blue.svg)](LICENSE)

</div>

---

## 目次

- [特徴](#-特徴)
- [コマンド](#-コマンド)
- [ルール](#-ルール)
- [設定](#%EF%B8%8F-設定)
- [導入](#-導入)
- [ビルド](#-ビルド)
- [ライセンス](#-ライセンス)

## ✨ 特徴

- 🖥️ **サーバーだけに入れれば動く**。クライアントは MOD 無しで接続でき、配布パックを変える必要はありません
- 🧪 **テレポートには代償がある**。申請した人に、毒と暗闇が 3 秒間付きます
- ⏱️ **クールダウン**つき。連続して使えないようにします
- 🗡️ **PvP から逃げられない**。他のプレイヤーに攻撃された直後は使えません。MOB・溶岩・落下などのダメージでは制限しません
- 🖱️ **チャットのクリックで承認・拒否**できます。`/tpaccept`・`/tpdeny` と打っても同じです
- 🌐 ネザーやエンドなど、**ディメンションをまたいだテレポート**にも対応しています
- 🚫 `/back` はありません

## 💬 コマンド

権限レベル 0 で、プレイヤーなら誰でも使えます。

| コマンド | 内容 |
|---|---|
| `/tpa <player>` | 相手のところへ**自分が**テレポートする申請を送る |
| `/tpahere <player>` | 自分のところへ**相手を**呼ぶ申請を送る |
| `/tpaccept [player]` | 自分宛ての申請を承認する（名前を省くと最新の申請） |
| `/tpdeny [player]` | 自分宛ての申請を拒否する（名前を省くと最新の申請） |
| `/tpacancel` | 自分が出した申請を取り消す |

申請を受けた人のチャットには、次のように表示されます。

> **[TPA]** Alice から TPA 申請が届きました（Alice があなたのところへテレポートします）。 🟩**[承認]** 🟥**[拒否]**（/tpaccept・/tpdeny でも可。60 秒で期限切れ）

## 📜 ルール

```mermaid
sequenceDiagram
    autonumber
    actor R as 申請者
    participant S as サーバー
    actor T as 相手
    R->>S: /tpa T または /tpahere T
    S-->>S: クールダウン・PvP 制限を確認
    S->>T: 申請を通知（[承認] [拒否]）
    T->>S: [承認] / /tpaccept
    S-->>S: 移動する側の PvP 制限を確認
    S->>R: テレポート（/tpa は R が、/tpahere は T が移動）
    S->>R: 代償: 毒 I と暗闇を 3 秒
```

| 項目 | 既定値 | 説明 |
|---|---|---|
| 申請の有効期限 | 60 秒 | 期限が切れると双方に通知します。1 人が出せる申請は同時に 1 件まで（出し直すと前の申請は置き換わります） |
| クールダウン | 60 秒 | テレポートが成功した時点から、**申請者**に掛かります |
| PvP 制限 | 10 秒 | 他のプレイヤーからダメージを受けた人（飛び道具を含む）は、申請を出すことも、自分が移動するテレポートもできません |
| 代償 | 毒 I・暗闇 3 秒 | テレポート後に**申請者**に付きます。`/tpa` なら移動した本人、`/tpahere` なら呼んだ人です |

> [!NOTE]
> クールダウンと PvP 制限の記録は、ログアウトしても消えません（戦闘中にログアウトして逃げるのを防ぐため）。消えるのはサーバーを停止したときです。

## ⚙️ 設定

初回起動時に `world/serverconfig/samuraitpa-server.toml` が作られます。

| キー | 既定値 | 説明 |
|---|---|---|
| `tpa.requestTimeoutSeconds` | `60` | 申請の有効期限（1〜3600） |
| `tpa.cooldownSeconds` | `60` | クールダウン（`0` で無効） |
| `tpa.pvpRestrictSeconds` | `10` | PvP 制限（`0` で無効） |
| `cost.poisonSeconds` | `3` | 毒の秒数（`0` で付けない） |
| `cost.poisonAmplifier` | `0` | 毒の強さ（`0` = 毒 I） |
| `cost.darknessSeconds` | `3` | 暗闇の秒数（`0` で付けない） |
| `cost.darknessAmplifier` | `0` | 暗闇の強さ |

## 📦 導入

1. [Releases](../../releases)、または自分でビルドした `samuraitpa-forge-1.20.1-<version>.jar` を、**サーバーの** `mods/` に置く
2. サーバーを再起動する

前提 MOD は要りません。クライアントにも入れる必要はありません。

## 🔨 ビルド

```sh
./gradlew build
# -> build/libs/samuraitpa-forge-1.20.1-<version>.jar
```

> [!IMPORTANT]
> Gradle 8.8 は Java 22 以降では起動できません。`JAVA_HOME` を **JDK 17〜21** に向けてから実行してください。コンパイル用の JDK 17 は、Gradle の toolchain（foojay）が自動で取得します。

| 項目 | バージョン |
|---|---|
| ForgeGradle | 6.0.54 |
| Gradle | 8.8 |
| マッピング | official（Mojang）1.20.1 |

## 📄 ライセンス

[MIT](LICENSE) © warasugitewara
