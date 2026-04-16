import Cocoa
import FlutterMacOS

@main
class AppDelegate: FlutterAppDelegate {
  private var statusItem: NSStatusItem?
  private var quitHoldTimer: Timer?
  private var quitHoldStartAt: Date?
  private var quitHolding = false
  private var allowImmediateTerminate = false
  private var lastCommandQAt: Date?
  private var localMonitor: Any?
  private var titleRestoreTimer: Timer?
  private var unreadCount: Int = 0
  private var loggedIn = false
  private var originalWindowTitle: String?

  override func applicationWillFinishLaunching(_ notification: Notification) {
    super.applicationWillFinishLaunching(notification)
    localizeMainMenu()
  }

  override func applicationDidFinishLaunching(_ notification: Notification) {
    super.applicationDidFinishLaunching(notification)
    localizeMainMenu()
    NotificationCenter.default.addObserver(
      self,
      selector: #selector(onAppDidBecomeActive),
      name: NSApplication.didBecomeActiveNotification,
      object: nil
    )
    DispatchQueue.main.async { [weak self] in
      self?.localizeMainMenu()
    }
    ensureStatusItem()
    updateStatusItemBadge()
    setupMethodChannel()
    installQuitLongPressMonitor()
  }

  deinit {
    if let monitor = localMonitor {
      NSEvent.removeMonitor(monitor)
    }
    NotificationCenter.default.removeObserver(self)
  }

  override func applicationShouldTerminateAfterLastWindowClosed(_ sender: NSApplication) -> Bool {
    return false
  }

  override func applicationSupportsSecureRestorableState(_ app: NSApplication) -> Bool {
    return true
  }

  override func applicationShouldTerminate(_ sender: NSApplication) -> NSApplication.TerminateReply {
    if allowImmediateTerminate {
      allowImmediateTerminate = false
      cancelQuitHold()
      return .terminateNow
    }
    if isCommandQEvent() {
      let now = Date()
      if let last = lastCommandQAt, now.timeIntervalSince(last) <= 1.2 {
        return .terminateNow
      }
      lastCommandQAt = now
      showQuitHint()
      return .terminateCancel
    }
    return .terminateNow
  }

  override func applicationShouldHandleReopen(_ sender: NSApplication, hasVisibleWindows flag: Bool) -> Bool {
    if !flag {
      showMainWindow()
    }
    return true
  }

  private func setupMethodChannel() {
    guard let flutterViewController = mainFlutterWindow?.contentViewController as? FlutterViewController else {
      return
    }

    let channel = FlutterMethodChannel(name: "im.desktop.shell", binaryMessenger: flutterViewController.engine.binaryMessenger)
    channel.setMethodCallHandler { [weak self] call, result in
      guard let self = self else {
        result(nil)
        return
      }

      switch call.method {
      case "setLoginState":
        let args = call.arguments as? [String: Any]
        let state = (args?["loggedIn"] as? Bool) ?? false
        self.loggedIn = state
        self.ensureStatusItem()
        if !state {
          self.unreadCount = 0
          NSApp.dockTile.badgeLabel = nil
        }
        self.updateStatusItemBadge()
        result(nil)
      case "setUnreadCount":
        let args = call.arguments as? [String: Any]
        let value = (args?["count"] as? Int) ?? 0
        self.unreadCount = max(0, value)
        self.ensureStatusItem()
        self.updateStatusItemBadge()
        result(nil)
      default:
        result(FlutterMethodNotImplemented)
      }
    }
  }

  private func ensureStatusItem() {
    if statusItem == nil {
      let item = NSStatusBar.system.statusItem(withLength: NSStatusItem.variableLength)
      if let button = item.button {
        button.target = self
        button.action = #selector(onStatusBarClick)
        button.image = statusBarIconImage()
        button.imagePosition = .imageLeading
      }
      statusItem = item
    }
  }

  private func updateStatusItemBadge() {
    guard let button = statusItem?.button else { return }
    let badge = unreadCount > 0 ? "\(min(unreadCount, 99))" : ""
    button.title = badge.isEmpty ? "" : " \(badge)"
    if unreadCount > 0 {
      button.toolTip = "未读消息: \(unreadCount)"
    } else {
      button.toolTip = loggedIn ? "ZChat 已登录" : "ZChat"
    }
    NSApp.dockTile.badgeLabel = unreadCount > 0 ? badge : nil
  }

  private func statusBarIconImage() -> NSImage? {
    if let icon = NSApp.applicationIconImage.copy() as? NSImage {
      icon.size = NSSize(width: 18, height: 18)
      return icon
    }
    return nil
  }

  @objc private func onStatusBarClick() {
    showMainWindow()
  }

  private func showMainWindow() {
    guard let window = mainFlutterWindow else { return }
    NSApp.setActivationPolicy(.regular)
    window.makeKeyAndOrderFront(nil)
    window.orderFrontRegardless()
    NSApp.activate(ignoringOtherApps: true)
  }

  private func installQuitLongPressMonitor() {
    localMonitor = NSEvent.addLocalMonitorForEvents(matching: [.keyDown, .keyUp]) { [weak self] event in
      guard let self = self else { return event }

      let isCommandQ = event.keyCode == 12 && event.modifierFlags.contains(.command)
      if event.type == .keyDown && isCommandQ {
        if !self.quitHolding {
          self.quitHolding = true
          self.lastCommandQAt = Date()
          self.showQuitHint()
          self.startQuitHoldTimer()
        }
        return nil
      }

      if event.type == .keyUp && event.keyCode == 12 {
        self.cancelQuitHold()
      }

      return event
    }
  }

  private func startQuitHoldTimer() {
    quitHoldStartAt = Date()
    quitHoldTimer?.invalidate()
    quitHoldTimer = Timer.scheduledTimer(withTimeInterval: 0.1, repeats: true) { [weak self] timer in
      guard let self = self else {
        timer.invalidate()
        return
      }

      if !self.isCommandQPressed() {
        self.cancelQuitHold()
        return
      }

      guard let start = self.quitHoldStartAt else { return }
      if Date().timeIntervalSince(start) >= 1.0 {
        self.allowImmediateTerminate = true
        self.cancelQuitHold()
        NSApp.terminate(nil)
      }
    }
  }

  private func cancelQuitHold() {
    quitHolding = false
    quitHoldStartAt = nil
    quitHoldTimer?.invalidate()
    quitHoldTimer = nil
  }

  private func isCommandQEvent() -> Bool {
    guard let event = NSApp.currentEvent else { return false }
    return event.type == .keyDown && event.keyCode == 12 && event.modifierFlags.contains(.command)
  }

  private func showQuitHint() {
    guard let window = mainFlutterWindow else { return }
    if originalWindowTitle == nil {
      originalWindowTitle = window.title
    }
    window.title = "长按或连按两次 ⌘Q 退出应用"
    titleRestoreTimer?.invalidate()
    titleRestoreTimer = Timer.scheduledTimer(withTimeInterval: 1.2, repeats: false) { [weak self] _ in
      guard let self = self, let restoreTitle = self.originalWindowTitle else { return }
      self.mainFlutterWindow?.title = restoreTitle
      self.originalWindowTitle = nil
    }
  }

  private func isCommandQPressed() -> Bool {
    let flags = CGEventSource.flagsState(.combinedSessionState)
    let commandDown = flags.contains(.maskCommand)
    let qDown = CGEventSource.keyState(.combinedSessionState, key: 12)
    return commandDown && qDown
  }

  @objc private func onAppDidBecomeActive() {
    localizeMainMenu()
  }

  private func localizeMainMenu() {
    guard let mainMenu = NSApp.mainMenu else { return }
    let appName = "ZChat"

    let topLevelMap: [String: String] = [
      "Edit": "编辑",
      "View": "视图",
      "Window": "窗口",
      "Help": "帮助",
      "File": "文件",
      "Services": "服务",
    ]

    for item in mainMenu.items {
      if item == mainMenu.item(at: 0) {
        item.title = appName
        item.submenu?.title = appName
      } else if let localized = topLevelMap[item.title] {
        item.title = localized
      }
      if let submenu = item.submenu {
        localizeMenuItems(in: submenu, appName: appName)
      }
    }
  }

  private func localizeMenuItems(in menu: NSMenu, appName: String) {
    let titleMap: [String: String] = [
      "Services": "服务",
      "Preferences…": "设置...",
      "Preferences...": "设置...",
      "Hide Others": "隐藏其他",
      "Show All": "全部显示",
      "Edit": "编辑",
      "Undo": "撤销",
      "Redo": "重做",
      "Cut": "剪切",
      "Copy": "复制",
      "Paste": "粘贴",
      "Paste and Match Style": "粘贴并匹配样式",
      "Delete": "删除",
      "Select All": "全选",
      "Find": "查找",
      "Find…": "查找...",
      "Find and Replace…": "查找与替换...",
      "Find Next": "查找下一个",
      "Find Previous": "查找上一个",
      "Use Selection for Find": "使用所选内容查找",
      "Jump to Selection": "跳转到所选内容",
      "Spelling and Grammar": "拼写和语法",
      "Show Spelling and Grammar": "显示拼写和语法",
      "Check Document Now": "立即检查文档",
      "Check Spelling While Typing": "输入时检查拼写",
      "Check Grammar With Spelling": "随拼写检查语法",
      "Correct Spelling Automatically": "自动更正拼写",
      "Substitutions": "替换",
      "Show Substitutions": "显示替换",
      "Smart Copy/Paste": "智能复制/粘贴",
      "Smart Quotes": "智能引号",
      "Smart Dashes": "智能破折号",
      "Smart Links": "智能链接",
      "Data Detectors": "数据检测器",
      "Text Replacement": "文本替换",
      "Transformations": "转换",
      "Make Upper Case": "转为大写",
      "Make Lower Case": "转为小写",
      "Capitalize": "首字母大写",
      "Speech": "朗读",
      "Start Speaking": "开始朗读",
      "Stop Speaking": "停止朗读",
      "View": "视图",
      "Enter Full Screen": "进入全屏",
      "Window": "窗口",
      "Minimize": "最小化",
      "Zoom": "缩放",
      "Bring All to Front": "前置全部窗口",
      "Help": "帮助",
    ]

    for item in menu.items {
      if item.title == "APP_NAME" {
        item.title = appName
      } else if item.title.hasPrefix("About ") {
        item.title = "关于 \(appName)"
      } else if item.title.hasPrefix("Hide ") {
        item.title = "隐藏 \(appName)"
      } else if item.title.hasPrefix("Quit ") {
        item.title = "退出 \(appName)"
      } else if item.title.hasSuffix(" Help") {
        item.title = "\(appName) 帮助"
      } else if let localized = titleMap[item.title] {
        item.title = localized
      }

      if item.keyEquivalent == "," {
        item.title = "设置..."
      }

      if let submenu = item.submenu {
        localizeMenuItems(in: submenu, appName: appName)
      }
    }
  }
}
