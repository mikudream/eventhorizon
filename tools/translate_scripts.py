import pathlib

ROOT = pathlib.Path(r"D:\DSH\eventhorizon")

launch = {
    "got root, doing magic fixes...": "已获取 root，正在执行修复…",
    "disabling ota updates to prevent a force update that patches the exploit": "正在禁用 OTA 更新，防止强制更新修补漏洞利用",
    "disabled ota updates, continuing...": "已禁用 OTA 更新，继续…",
    "checking for killswitch (meta should not have implemented this)": "正在检查 killswitch（meta 本不该加入这个）",
    "killswitch found :O, dw i will delete it": "发现 killswitch :O，我这就删掉它",
    "killswitch removed :D, continuing...": "killswitch 已删除 :D，继续…",
    "no killswitch found :D, continuing...": "未发现 killswitch :D，继续…",
    "starting magisk setup... (may take a while, don't touch anything)": "正在启动 Magisk 安装…（可能需要一些时间，请勿操作）",
}

setup = {
    "Please run `./build.py emulator` instead of directly executing the script!":
        "请改用 `./build.py emulator`，不要直接执行该脚本！",
    "uninstalling old magisk apk": "正在卸载旧的 Magisk APK",
    "Checking for Magisk installation/update...": "正在检查 Magisk 安装/更新…",
    "Magisk currently installed. Checking details...": "已安装 Magisk，正在检查详情…",
    "Installed Magisk versionCode: $INSTALLED_VER": "已安装 Magisk versionCode：$INSTALLED_VER",
    "Bundled Magisk versionCode:  $BUNDLED_VER": "内置 Magisk versionCode：  $BUNDLED_VER",
    "Installed signature: $INSTALLED_SIG": "已安装签名：$INSTALLED_SIG",
    "Expected signature:  67df3331": "预期签名：  67df3331",
    "Signature mismatch! Uninstalling old Magisk...": "签名不匹配！正在卸载旧 Magisk…",
    "Same signature, newer version found. Updating in place...": "签名一致且发现更新版本，正在原地更新…",
    "Magisk updated successfully.": "Magisk 更新成功。",
    "Magisk is up-to-date. Skipping reinstall.": "Magisk 已是最新，跳过重装。",
    "Magisk not installed. Will install.": "未安装 Magisk，即将安装。",
    "Installing Magisk (Attempt $ATTEMPT/$MAX_ATTEMPTS)...": "正在安装 Magisk（第 $ATTEMPT/$MAX_ATTEMPTS 次）…",
    "Magisk installed successfully.": "Magisk 安装成功。",
    "Installation failed. Retrying in 5 seconds...": "安装失败，5 秒后重试…",
}

for name, mapping in (("launch.sh", launch), ("live_setup.sh", setup)):
    p = ROOT / "app/src/main/assets/exploit" / name
    text = p.read_text(encoding="utf-8")
    for old, new in mapping.items():
        if text.count(old) != 1:
            raise SystemExit(f"{name}: 未唯一匹配 {old!r} (count={text.count(old)})")
        text = text.replace(old, new)
    # "FATAL" 只出现在 live_setup.sh，且出现两次
    fatal = "FATAL: Could not install Magisk after $MAX_ATTEMPTS attempts. Aborting setup."
    if name == "live_setup.sh":
        if text.count(fatal) != 2:
            raise SystemExit(f"{name}: FATAL 行匹配数 {text.count(fatal)}")
        text = text.replace(
            fatal,
            "致命错误：尝试 $MAX_ATTEMPTS 次后仍无法安装 Magisk，正在中止设置。",
        )
    p.write_text(text, encoding="utf-8", newline="\n")
    print(f"{name}: OK")
