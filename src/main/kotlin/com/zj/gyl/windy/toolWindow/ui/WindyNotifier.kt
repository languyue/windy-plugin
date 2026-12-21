package com.zj.gyl.windy.toolWindow.ui

import com.intellij.notification.NotificationGroupManager
import com.intellij.notification.NotificationType
import com.intellij.openapi.application.ApplicationManager
import com.intellij.openapi.project.Project

/**
 * 统一的通知入口，保证通知在 EDT 上发送，且兼容旧版通知组配置。
 */
object WindyNotifier {

    fun info(project: Project?, title: String, message: String) =
        notify(project, title, message, NotificationType.INFORMATION)

    fun error(project: Project?, title: String, message: String) =
        notify(project, title, message, NotificationType.ERROR)

    fun warn(project: Project?, title: String, message: String) =
        notify(project, title, message, NotificationType.WARNING)

    private fun notify(project: Project?, title: String, message: String, type: NotificationType) {
        val titleName = if (title.length > 19) title.substring(0, 19) + ".." else title
        ApplicationManager.getApplication().invokeLater {
            NotificationGroupManager.getInstance()
                .getNotificationGroup("Windy Notification Group")
                .createNotification(titleName, message, type)
                .notify(project)
        }
    }
}
