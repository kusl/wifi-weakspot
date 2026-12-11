package com.github.kusl.wifiweakspot.core.i18n.zhhans

import com.github.kusl.wifiweakspot.core.i18n.SettingsStrings

object ZhHansSettingsStrings : SettingsStrings {
    override val networkPreview = "网络预览"
    override val sectionBackup = "备份"
    override val backupScope = "将地图、平面图图片和房间测量数据保存到您选择的文件。备份不包含设置和诊断历史记录。"
    override val exportBackup = "保存备份"
    override val restoreBackup = "恢复备份"
    override val restoreBackupExplanation = "请选择 WiFi Weakspot 备份。地图将作为副本添加，现有房间测量数据将保留。当前数据不会被替换。"
    override val backupSaved = "备份已保存。"
    override val backupRestored = "备份已恢复。"
    override val backupAlreadyRestored = "此备份已恢复过。"
    override val backupExportFailed = "无法保存备份。请检查可用空间后重试。"
    override val backupRestoreFailed = "无法完成恢复。请检查备份文件和可用空间，然后使用同一文件重试。"

    override val sectionScanning = "扫描"

    override val fasterScansThrottled = "Android 允许每 2 分钟扫描 4 次"
    override val sectionAppearance = "外观"
    override val themeAuto = "自动"
    override val themeLight = "浅色"
    override val themeDark = "深色"
    override val colorStyle = "配色风格"
    override val styleExpressive = "表现力"
    override val styleVibrant = "鲜艳"
    override val styleTonal = "柔和色调"
    override val styleCmf = "柔和"
    override val showSignalAs = "信号显示方式"
    override val sectionComfort = "使用体验"

    override val reduceMotionTitle = "减少动画效果"

    override val hapticsSubtitle = "点击和显示结果时振动"








    override val sectionAbout = "关于"

    override fun aboutApp(appName: String) = "关于${appName}"
    override fun version(version: String) = "版本${version}"
    override val replayIntroTitle = "重新查看入门介绍"

    override val wallpaperColors = "壁纸颜色"
    override val colorIndigo = "靛蓝"
    override val colorOrange = "橙色"
    override val colorAmber = "琥珀色"
    override val colorGreen = "绿色"
    override val colorTeal = "蓝绿色"

    override val colorCyan = "青色"
    override val colorBlue = "蓝色"
    override val colorPurple = "紫色"
    override val colorPink = "粉色"

    override val tagline = "找出家中 Wi-Fi 信号弱的地方"
    override val openSourceLicense = "开源·Apache 2.0"
    override val feedbackTitle = "反馈"
    override val feedbackBody = "想法和错误报告"

    override val privacySummary = "除非你主动分享，否则结果只保存在你的设备上。"
    override val privacyPolicy = "隐私政策"

    override val notNow = "暂时不用"

    override val getStarted = "开始使用"

    override val welcomeHeadline = "找出家中的\nWi-Fi 信号弱点"

    override val welcomeBody = "看看哪里信号弱，以及如何改善。"
    override val featureRoomsTitle = "测量每个房间"

    override val featureRoomsBody = "找出信号较弱的房间。"

    override val featureRouterTitle = "检查路由器"

    override val featureRouterBody = "查看路由器的响应速度。"

    override val featureNearbyTitle = "查看附近网络"

    override val featureNearbyBody = "寻找重叠较少的信道。"

    override val logTitle = "日志"
    override val logSubtitle = "应用的运行记录，用于报告问题"
    override val logExplanation = "WiFi Weakspot 会记录它在这部手机上的运行情况。除非你复制或分享，否则不会发送到任何地方。日志可能包含网络名称和设备地址，分享前请先检查。"
    override val logCopy = "复制"
    override val logShare = "分享文件"
    override val logClear = "清除"
    override val logCopied = "已复制日志"
    override val logShareFailed = "无法分享日志"
    override val logEmpty = "暂无日志"
    override val logFilterAll = "全部"
    override val logFilterInfo = "信息"
    override val logFilterWarnings = "警告"
    override val logFilterErrors = "错误"
    override val reportProblem = "报告问题"
    override fun logCount(shown: Int, total: Int) = "显示 $shown / $total 行"
    override fun basedOn(author: String) = "基于 $author 开发的 WiFi Weakspot"
}
