# Cici · 豆包国际版（Dola 对话版）Android

> 按「登录拦阻页 → Dola 对话页」设计稿 1:1 复刻的安卓客户端：手机号 / 邮箱验证码登录、Apple 授权登录、Google 登录跳转、扫码登录，以及 AI 问答。

## 下载 / Download

| 文件 | 说明 |
| --- | --- |
| **Cici-v1.3.apk** | 已签名，可直接安装（minSdk 21 / Android 5.0+），见 [Releases](../../releases/latest) |

> 安装时如提示「未知来源」，在系统设置中允许本应用安装未知应用即可。若手机上装过包名 `com.cici.app` 的早期版本，两者可共存，不冲突。

## 功能

- **登录拦阻页（图1）**：Welcome back / Email or phone number / Continue / Google / Apple / QR code，右上角 **X** 点击直接进入对话页。
- **手机号 / 邮箱登录**：Continue 后进入 6 位验证码页（含 60 秒重发倒计时），输入任意 6 位数字即登录成功。
- **Google 登录**：跳转系统浏览器打开 Google 账号页；返回后明确提示「安卓应用内无法完成 Google 登录」。
- **Apple 登录**：跳转浏览器完成 Apple ID 登录，返回后自动授权并进入已登录状态。
- **QR code**：弹出扫码登录弹窗，二维码为设计稿原图。
- **对话页（图2）**：顶栏 Dola / 内容由 AI 生成、蓝色「立即登录，解锁更多功能 →」横幅、大头像、开场白、底部输入框 + 麦克风 + 发送按钮，画面无水印。
- **AI 问答**：输入文本发送 → 思考动画 → 返回回答，保留多轮上下文。

## AI 服务

- 唯一入口：**DeepSeek** 对话接口 `https://api.deepseek.com/chat/completions`，模型 `deepseek-chat`。
- 鉴权信息内置在原生层（`MainActivity.AI_KEY`），界面无任何设置项；请求由 `MainActivity.Bridge.chat` 直接发出，规避 WebView 跨域限制。
- 说明：由于密钥内置于安装包，请仅在个人测试场景分发该 APK。

## 技术实现

- 原生 Java + WebView 渲染，无第三方依赖（APK 约 534 KB）。
- 构建：`aapt2 → javac → d8 → zipalign → apksigner`，脚本见 `build.sh`（需 JDK 17 + Android SDK build-tools 34）。
- 签名：自签名证书 `CN=Cici, O=Cici`，SHA-256 `bb950ade119b04e1858d3a6813aeb26c4254833a9e2d7935cbcd92b1093b5bde`。
- 包名 `com.cici.dola`，应用名 `Cici`，图标使用所提供的角色头像。

## 目录

```
AndroidManifest.xml        清单（INTERNET 权限、Launcher）
src/com/cici/dola/         MainActivity：WebView 容器 + 原生桥（AI 请求 / 打开浏览器 / 返回键）
assets/index.html          全部界面与交互（登录、验证码、对话）
assets/avatar.png          角色头像（圆形透明底）
assets/qr.png              扫码登录二维码
res/                       图标与主题
build.sh                   一键构建并签名
```
> 仓库中的密钥已替换为占位符，直接编译需填入自己的 DeepSeek Key；发布的 APK 已内置可用密钥。
