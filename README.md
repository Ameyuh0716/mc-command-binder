# Command Binder

[![MC Version](https://img.shields.io/badge/Minecraft-1.12.2-green.svg)](https://minecraft.net)
[![Forge](https://img.shields.io/badge/Forge-14.23.5-orange.svg)](https://files.minecraftforge.net/)

一个 1.12.2 Forge **客户端 Mod**：把服务器指令绑定到按键，不用每次手打。

## 功能

- 游戏内配置界面，可视化添加 / 编辑 / 删除绑定
- 每条绑定可设置：备注名、完整指令、按键、启用状态
- 「打开配置界面」的按键本身也可自定义（默认 `K`）
- 纯客户端：服务端不需要安装，指令权限取决于你账号在该服务器的权限
- 按住按键只触发一次（上升沿），不会刷屏
- 打开背包 / 聊天框 / 任何界面时不会误触发

## 用法

1. 把 `cmdbinder-1.0.0.jar` 放进 `.minecraft/mods/`。
2. 进游戏后按 **K**（默认）打开配置界面。
3. 点「添加」新建一条绑定，选中它点「编辑」：
   - **备注名**：仅用于显示
   - **服务器指令**：填完整指令，例如 `/home`、`/sethome`、`/tpa Ameyuh`
   - **按键**：点按钮后按你想绑的键（Esc 取消捕获）
   - **状态**：启用 / 停用
4. 「保存」后回到列表，**在游戏中按那个键即会发送指令**。
5. 点「配置键...」可修改打开配置界面的按键。
6. 配置保存在 `config/cmdbinder.json`，改完即时生效，无需重启。

### 注意事项

- 同一个键若被多条绑定占用，只触发列表中**第一个启用且匹配**的指令。
- 指令以 `/` 开头由服务器解析；没有对应权限的指令会被服务器拒绝。
- 这是客户端 Mod，不会也不能绕过服务器权限。

## 构建

需要 JDK8 与 ForgeGradle 4.9：

```bash
JAVA_HOME=/path/to/jdk8 gradle build --no-daemon
```

产物在 `build/libs/cmdbinder-<version>.jar`，已包含 reobf 处理，可直接放进 `mods/`。

##  License

MIT
