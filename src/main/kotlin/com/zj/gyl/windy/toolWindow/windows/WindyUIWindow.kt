package com.zj.gyl.windy.toolWindow.windows

import com.intellij.icons.AllIcons
import com.intellij.ide.util.PropertiesComponent
import com.intellij.openapi.actionSystem.ActionManager
import com.intellij.openapi.actionSystem.ActionPlaces
import com.intellij.openapi.actionSystem.AnAction
import com.intellij.openapi.actionSystem.AnActionEvent
import com.intellij.openapi.actionSystem.DefaultActionGroup
import com.intellij.openapi.application.ApplicationManager
import com.intellij.openapi.project.Project
import com.intellij.openapi.ui.ComboBox
import com.intellij.openapi.ui.Messages
import com.intellij.openapi.wm.ToolWindow
import com.intellij.ui.components.JBLabel
import com.intellij.ui.components.JBPanel
import com.intellij.ui.components.JBScrollPane
import com.intellij.ui.components.JBTabbedPane
import com.intellij.ui.table.JBTable
import com.intellij.util.ui.JBFont
import com.intellij.util.ui.JBUI
import com.intellij.util.ui.UIUtil
import com.zj.gyl.windy.services.DataLoadListener
import com.zj.gyl.windy.services.WindyApplicationService
import com.zj.gyl.windy.services.entity.Constants
import com.zj.gyl.windy.services.entity.PipelineHistoryDto
import com.zj.gyl.windy.services.entity.ServiceDto
import com.zj.gyl.windy.services.entity.StatusType
import com.zj.gyl.windy.services.exception.AuthException
import com.zj.gyl.windy.toolWindow.ui.MutedCellRenderer
import com.zj.gyl.windy.toolWindow.ui.PrimaryCellRenderer
import com.zj.gyl.windy.toolWindow.ui.PriorityCellRenderer
import com.zj.gyl.windy.toolWindow.ui.StatusCellRenderer
import com.zj.gyl.windy.toolWindow.ui.WindyNotifier
import java.awt.BorderLayout
import java.awt.Dimension
import java.awt.GridBagConstraints
import java.awt.GridBagLayout
import java.awt.Point
import java.awt.Toolkit
import java.awt.datatransfer.StringSelection
import java.awt.event.MouseAdapter
import java.awt.event.MouseEvent
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import javax.swing.Icon
import javax.swing.JCheckBoxMenuItem
import javax.swing.JComponent
import javax.swing.JMenu
import javax.swing.JMenuItem
import javax.swing.JPanel
import javax.swing.JPopupMenu
import javax.swing.ListSelectionModel
import javax.swing.SwingUtilities
import javax.swing.table.AbstractTableModel
import javax.swing.table.TableCellRenderer

/**
 * 业务主界面：遵循 IDEA 工具窗口的原生结构与视觉规范。
 * 页面结构为平台 Tab + ActionToolbar + JBTable，
 * 颜色、字体均取自平台主题 token，自动适配明暗主题、HiDPI 与经典/新 UI。
 * 退出登录作为工具窗口标题栏操作（title action）展示。
 */
class WindyUIWindow(private val toolWindow: ToolWindow) {

    private val project: Project = toolWindow.project
    private val windyService: WindyApplicationService
        get() = ApplicationManager.getApplication().getService(WindyApplicationService::class.java)

    private val demandModel = ItemTableModel(ItemKind.DEMAND)
    private val bugModel = ItemTableModel(ItemKind.BUG)
    private val workModel = ItemTableModel(ItemKind.WORK)
    private val historyModel = PipelineHistoryTableModel()
    private val demandCountLabel = JBLabel()
    private val bugCountLabel = JBLabel()
    private val workCountLabel = JBLabel()
    private val historyCountLabel = JBLabel()
    private val serviceCombo = ComboBox<ServiceDto>(emptyArray())
    private var historyTable: JBTable? = null
    private var updatingServices = false

    fun getContent(): JPanel {
        installTitleActions()
        val root = JBPanel<JBPanel<*>>(BorderLayout())
        val tabbedPane = JBTabbedPane().apply {
            addTab("需求", AllIcons.General.Note, createItemTab(ItemKind.DEMAND, demandModel, demandCountLabel))
            addTab("缺陷", AllIcons.General.Warning, createItemTab(ItemKind.BUG, bugModel, bugCountLabel))
            addTab("任务", AllIcons.General.TodoDefault, createItemTab(ItemKind.WORK, workModel, workCountLabel))
            addTab("流水线", AllIcons.Actions.Execute, createPipelineTab())
            addTab("AI 助手", AllIcons.Actions.Lightning, AiAssistantPanel(project).getContent())
        }
        root.add(tabbedPane, BorderLayout.CENTER)
        refreshAll()
        return root
    }

    private fun installTitleActions() {
        val logout = object : AnAction("退出登录", "退出当前账号", AllIcons.Actions.Exit) {
            override fun actionPerformed(e: AnActionEvent) {
                confirmLogout()
            }
        }
        toolWindow.setTitleActions(listOf(logout))
    }

    private fun styleItemTable(table: JBTable, kind: ItemKind) {
        table.setShowGrid(false)
        table.intercellSpacing = Dimension(0, 0)
        table.fillsViewportHeight = true
        table.autoCreateRowSorter = true
        table.selectionModel.selectionMode = ListSelectionModel.SINGLE_SELECTION
        table.rowHeight = table.getFontMetrics(table.font).height + JBUI.scale(8)
        table.emptyText.text = "暂无${kind.title}数据"
        when (kind) {
            ItemKind.DEMAND -> {
                configureColumn(table, 0, PrimaryCellRenderer(), 300)
                configureColumn(table, 1, StatusCellRenderer(), 90, 120)
                configureColumn(table, 2, PriorityCellRenderer(), 80, 100)
                configureColumn(table, 3, MutedCellRenderer(), 160)
            }
            ItemKind.BUG -> {
                configureColumn(table, 0, PrimaryCellRenderer(), 300)
                configureColumn(table, 1, StatusCellRenderer(), 90, 120)
                configureColumn(table, 2, PriorityCellRenderer(), 80, 100)
                configureColumn(table, 3, MutedCellRenderer(), 110, 140)
                configureColumn(table, 4, MutedCellRenderer(), 160)
            }
            ItemKind.WORK -> {
                configureColumn(table, 0, StatusCellRenderer(), 110, 140)
                configureColumn(table, 1, PrimaryCellRenderer(), 280)
                configureColumn(table, 2, MutedCellRenderer(), 170)
            }
        }
    }

    private fun configureColumn(
        table: JBTable,
        index: Int,
        renderer: TableCellRenderer,
        preferredWidth: Int,
        maxWidth: Int = -1
    ) {
        table.columnModel.getColumn(index).apply {
            cellRenderer = renderer
            this.preferredWidth = JBUI.scale(preferredWidth)
            if (maxWidth > 0) {
                this.maxWidth = JBUI.scale(maxWidth)
            }
        }
    }

    private fun createItemTab(kind: ItemKind, model: ItemTableModel, countLabel: JBLabel): JComponent {
        val table = JBTable(model)
        styleItemTable(table, kind)
        attachItemListeners(table, kind, model)

        val actions = mutableListOf<AnAction>()
        if (kind == ItemKind.WORK) {
            actions.add(toolbarAction("新增工作项", "新增工作项", AllIcons.General.Add) { openNewWorkDialog() })
        }
        actions.add(
            toolbarAction("刷新${kind.title}", "刷新${kind.title}列表", AllIcons.Actions.Refresh) {
                refreshKind(kind)
            }
        )

        val toolbarPanel = JBPanel<JBPanel<*>>(BorderLayout()).apply {
            border = JBUI.Borders.empty(4, 8, 4, 4)
            isOpaque = false
        }
        countLabel.font = JBFont.small()
        countLabel.foreground = UIUtil.getContextHelpForeground()
        toolbarPanel.add(countLabel, BorderLayout.WEST)
        toolbarPanel.add(createToolbar(table, actions), BorderLayout.EAST)

        val panel = JBPanel<JBPanel<*>>(BorderLayout())
        panel.add(toolbarPanel, BorderLayout.NORTH)
        panel.add(JBScrollPane(table).apply { border = JBUI.Borders.empty(0) }, BorderLayout.CENTER)
        return panel
    }

    private fun createPipelineTab(): JComponent {
        serviceCombo.addActionListener { if (!updatingServices) loadHistoriesForSelectedService() }
        serviceCombo.preferredSize = Dimension(JBUI.scale(220), serviceCombo.preferredSize.height)

        val table = JBTable(historyModel)
        styleHistoryTable(table)
        attachHistoryListeners(table)
        historyTable = table

        val refreshServicesButton = createToolbar(
            table,
            listOf(toolbarAction("", "刷新服务列表", AllIcons.Actions.Refresh) { refreshServices() })
        )
        val selectors = JBPanel<JBPanel<*>>(GridBagLayout()).apply {
            border = JBUI.Borders.empty(6, 8, 2, 8)
            isOpaque = false
        }
        selectors.add(
            JBLabel("服务").apply { foreground = UIUtil.getContextHelpForeground() },
            GridBagConstraints().apply {
                gridx = 0
                gridy = 0
                anchor = GridBagConstraints.WEST
                insets = JBUI.insets(0, 0, 0, 8)
            }
        )
        selectors.add(
            serviceCombo,
            GridBagConstraints().apply {
                gridx = 1
                gridy = 0
                anchor = GridBagConstraints.WEST
            }
        )
        selectors.add(
            refreshServicesButton,
            GridBagConstraints().apply {
                gridx = 2
                gridy = 0
                anchor = GridBagConstraints.WEST
                insets = JBUI.insets(0, 4, 0, 0)
            }
        )
        selectors.add(
            JBPanel<JBPanel<*>>().apply { isOpaque = false },
            GridBagConstraints().apply {
                gridx = 3
                gridy = 0
                weightx = 1.0
                fill = GridBagConstraints.HORIZONTAL
            }
        )

        val actions = listOf(
            toolbarAction("运行", "选择流水线与分支并触发运行", AllIcons.Actions.Execute) { openRunPipelineDialog() },
            toolbarAction("创建变更", "为当前服务创建代码变更", AllIcons.General.Add) { openCreateChangeDialog() },
            toolbarAction("取消执行", "取消选中的运行中执行记录", AllIcons.Actions.Suspend) { cancelSelectedHistory() },
            toolbarAction("刷新记录", "刷新当前服务的流水线执行记录", AllIcons.Actions.Refresh) {
                loadHistoriesForSelected()
            }
        )

        val actionPanel = JBPanel<JBPanel<*>>(BorderLayout()).apply {
            border = JBUI.Borders.empty(2, 8, 4, 4)
            isOpaque = false
        }
        historyCountLabel.font = JBFont.small()
        historyCountLabel.foreground = UIUtil.getContextHelpForeground()
        actionPanel.add(historyCountLabel, BorderLayout.WEST)
        actionPanel.add(createToolbar(table, actions), BorderLayout.EAST)

        val header = JBPanel<JBPanel<*>>(BorderLayout())
        header.add(selectors, BorderLayout.CENTER)
        header.add(actionPanel, BorderLayout.SOUTH)

        val panel = JBPanel<JBPanel<*>>(BorderLayout())
        panel.add(header, BorderLayout.NORTH)
        panel.add(JBScrollPane(table).apply { border = JBUI.Borders.empty(0) }, BorderLayout.CENTER)
        return panel
    }

    private fun styleHistoryTable(table: JBTable) {
        table.setShowGrid(false)
        table.intercellSpacing = Dimension(0, 0)
        table.fillsViewportHeight = true
        table.autoCreateRowSorter = true
        table.selectionModel.selectionMode = ListSelectionModel.SINGLE_SELECTION
        table.rowHeight = table.getFontMetrics(table.font).height + JBUI.scale(8)
        table.emptyText.text = "暂无流水线执行记录"
        table.columnModel.getColumn(0).apply {
            cellRenderer = StatusCellRenderer()
            preferredWidth = JBUI.scale(90)
            maxWidth = JBUI.scale(110)
        }
        table.columnModel.getColumn(1).apply {
            cellRenderer = PrimaryCellRenderer()
            preferredWidth = JBUI.scale(180)
        }
        table.columnModel.getColumn(2).apply {
            cellRenderer = PrimaryCellRenderer()
            preferredWidth = JBUI.scale(140)
        }
        table.columnModel.getColumn(3).apply {
            cellRenderer = MutedCellRenderer()
            preferredWidth = JBUI.scale(150)
        }
        table.columnModel.getColumn(4).apply {
            cellRenderer = MutedCellRenderer()
            preferredWidth = JBUI.scale(70)
        }
        table.columnModel.getColumn(5).apply {
            cellRenderer = MutedCellRenderer()
            preferredWidth = JBUI.scale(150)
        }
    }

    private fun attachItemListeners(table: JBTable, kind: ItemKind, model: ItemTableModel) {
        table.addMouseListener(object : MouseAdapter() {
            override fun mousePressed(e: MouseEvent) = handlePopup(e)

            override fun mouseReleased(e: MouseEvent) = handlePopup(e)

            private fun handlePopup(e: MouseEvent) {
                if (!e.isPopupTrigger) return
                val row = table.rowAtPoint(e.point)
                if (row < 0) return
                table.setRowSelectionInterval(row, row)
                val item = model.getRow(table.convertRowIndexToModel(row))
                showItemPopup(table, kind, item, e.point)
            }

            override fun mouseClicked(e: MouseEvent) {
                if (e.clickCount == 2 && SwingUtilities.isLeftMouseButton(e)) {
                    val row = table.rowAtPoint(e.point)
                    if (row < 0) return
                    model.getRow(table.convertRowIndexToModel(row))?.let { copyToClipboard(it.id) }
                }
            }
        })
    }

    private fun attachHistoryListeners(table: JBTable) {
        table.addMouseListener(object : MouseAdapter() {
            override fun mousePressed(e: MouseEvent) = handlePopup(e)

            override fun mouseReleased(e: MouseEvent) = handlePopup(e)

            private fun handlePopup(e: MouseEvent) {
                if (!e.isPopupTrigger) return
                val row = table.rowAtPoint(e.point)
                if (row < 0) return
                table.setRowSelectionInterval(row, row)
                val history = historyModel.getRow(table.convertRowIndexToModel(row)) ?: return
                val menu = JPopupMenu()
                if (history.status == PIPELINE_STATUS_RUNNING) {
                    val cancelItem = JMenuItem("取消执行")
                    cancelItem.addActionListener { cancelHistoryExecution(history) }
                    menu.add(cancelItem)
                    menu.addSeparator()
                }
                val copyHistory = JMenuItem("复制历史 ID")
                copyHistory.addActionListener { copyToClipboard(history.historyId) }
                val copyPipeline = JMenuItem("复制流水线 ID")
                copyPipeline.addActionListener { copyToClipboard(history.pipelineId) }
                val copyBranch = JMenuItem("复制分支")
                copyBranch.addActionListener { copyToClipboard(history.branch) }
                menu.add(copyHistory)
                menu.add(copyPipeline)
                menu.add(copyBranch)
                menu.show(table, e.point.x, e.point.y)
            }

            override fun mouseClicked(e: MouseEvent) {
                if (e.clickCount == 2 && SwingUtilities.isLeftMouseButton(e)) {
                    val row = table.rowAtPoint(e.point)
                    if (row >= 0) {
                        historyModel.getRow(table.convertRowIndexToModel(row))?.let { copyToClipboard(it.historyId) }
                    }
                }
            }
        })
    }

    private fun createToolbar(table: JBTable, actions: List<AnAction>): JComponent {
        val group = DefaultActionGroup()
        actions.forEach { group.add(it) }
        val toolbar = ActionManager.getInstance().createActionToolbar(
            ActionPlaces.TOOLWINDOW_CONTENT,
            group,
            true
        )
        toolbar.targetComponent = table
        return toolbar.component
    }

    private fun toolbarAction(
        text: String,
        tooltip: String,
        icon: Icon,
        handler: () -> Unit
    ): AnAction = object : AnAction(text, tooltip, icon) {
        override fun actionPerformed(e: AnActionEvent) {
            handler()
        }
    }

    private fun showItemPopup(table: JBTable, kind: ItemKind, item: ItemRow?, point: Point) {
        item ?: return
        val menu = JPopupMenu()
        val statuses = statusListFor(kind)
        val statusMenu = JMenu("切换状态")
        if (statuses.isEmpty()) {
            val loadingItem = JMenuItem("状态列表加载中...")
            loadingItem.isEnabled = false
            statusMenu.add(loadingItem)
        } else {
            statuses.forEach { status ->
                val menuItem = JCheckBoxMenuItem(status.statusName, status.value == item.status)
                menuItem.addActionListener {
                    if (status.value != item.status) {
                        changeItemStatus(kind, item, status.value, status.statusName)
                    }
                }
                statusMenu.add(menuItem)
            }
        }
        menu.add(statusMenu)
        menu.addSeparator()
        val copyItem = JMenuItem("复制 ID")
        copyItem.addActionListener { copyToClipboard(item.id) }
        menu.add(copyItem)
        menu.show(table, point.x, point.y)
    }

    private fun changeItemStatus(kind: ItemKind, item: ItemRow, status: Int, statusName: String) {
        executeAsync({
            when (kind) {
                ItemKind.DEMAND -> windyService.updateDemandStatus(item.id, status)
                ItemKind.BUG -> windyService.updateBugStatus(item.id, status)
                ItemKind.WORK -> windyService.updateWorkStatus(item.id, status)
            }
        }) { success ->
            if (success) {
                WindyNotifier.info(project, kind.title, "[${item.name}] 状态已更新为 $statusName")
                refreshKind(kind)
            } else {
                WindyNotifier.error(project, kind.title, "[${item.name}] 状态更新失败")
            }
        }
    }

    private fun refreshAll() {
        refreshServices()
        windyService.load(
            onComplete = {
                SwingUtilities.invokeLater {
                    refreshDemand()
                    refreshBug()
                    refreshWork()
                }
            },
            onAuthExpired = { switchToLoginPage() }
        )
    }

    private fun refreshKind(kind: ItemKind) {
        when (kind) {
            ItemKind.DEMAND -> refreshDemand()
            ItemKind.BUG -> refreshBug()
            ItemKind.WORK -> refreshWork()
        }
    }

    private fun refreshDemand() {
        windyService.asyncDemandData(uiListener {
            val page = windyService.demandPage ?: return@uiListener
            demandCountLabel.text = "共 ${page.total} 条"
            demandModel.setRows(page.getList().map { item ->
                ItemRow(
                    id = item.demandId,
                    name = item.demandName,
                    status = item.status,
                    statusName = statusNameFor(ItemKind.DEMAND, item.status),
                    level = item.level,
                    createTime = item.createTime
                )
            })
        })
    }

    private fun refreshBug() {
        windyService.asyncBugData(uiListener {
            val page = windyService.bugPage ?: return@uiListener
            bugCountLabel.text = "共 ${page.total} 条"
            bugModel.setRows(page.getList().map { item ->
                ItemRow(
                    id = item.bugId,
                    name = item.bugName,
                    status = item.status,
                    statusName = statusNameFor(ItemKind.BUG, item.status),
                    level = item.level,
                    createTime = item.createTime
                )
            })
        })
    }

    private fun refreshWork() {
        windyService.asyncWorkData(uiListener {
            val page = windyService.workPage ?: return@uiListener
            workCountLabel.text = "共 ${page.total} 条"
            workModel.setRows(page.getList().map { item ->
                ItemRow(
                    id = item.taskId,
                    name = item.taskName,
                    status = item.status,
                    statusName = statusNameFor(ItemKind.WORK, item.status),
                    createTime = item.createTime
                )
            })
        })
    }

    private fun refreshServices() {
        windyService.asyncServiceData(uiListener {
            val services = windyService.serviceList.orEmpty()
            updatingServices = true
            try {
                val previous = serviceCombo.selectedItem as? ServiceDto
                serviceCombo.removeAllItems()
                services.forEach { serviceCombo.addItem(it) }
                val restored = services.firstOrNull { it.serviceId == previous?.serviceId }
                    ?: services.firstOrNull()
                if (restored != null) serviceCombo.selectedItem = restored
            } finally {
                updatingServices = false
            }
            loadHistoriesForSelectedService()
        })
    }

    private fun loadHistoriesForSelectedService() {
        val service = serviceCombo.selectedItem as? ServiceDto
        if (service == null) {
            historyModel.setRows(emptyList())
            historyCountLabel.text = ""
            return
        }
        loadHistoriesFor(service.serviceId)
    }

    private fun loadHistoriesFor(serviceId: String) {
        windyService.asyncPipelineHistories(serviceId, uiListener {
            if (currentServiceId() != serviceId) return@uiListener
            val page = windyService.pipelineHistoryPage
            historyCountLabel.text = "共 ${page?.total ?: 0} 条"
            historyModel.setRows(page?.getList().orEmpty().map { history ->
                PipelineHistoryRow(
                    historyId = history.historyId.orEmpty(),
                    pipelineId = history.pipelineId.orEmpty(),
                    pipelineName = history.pipelineName?.takeIf { it.isNotBlank() }
                        ?: history.pipelineId.orEmpty(),
                    branch = history.branch.orEmpty(),
                    statusName = pipelineStatusName(history.pipelineStatus),
                    status = history.pipelineStatus,
                    stageText = historyStageText(history),
                    durationText = historyDurationText(history),
                    timeText = formatTimestamp(history.startTime ?: history.createTime)
                )
            })
        })
    }

    private fun loadHistoriesForSelected() {
        val serviceId = currentServiceId()
        if (serviceId == null) {
            WindyNotifier.info(project, "流水线", "请先选择服务")
            return
        }
        loadHistoriesFor(serviceId)
    }

    private fun currentServiceId(): String? =
        (serviceCombo.selectedItem as? ServiceDto)?.serviceId

    private fun openRunPipelineDialog() {
        val service = serviceCombo.selectedItem as? ServiceDto
        if (service == null) {
            WindyNotifier.info(project, "流水线", "请先选择服务")
            return
        }
        val dialog = RunPipelineDialog(project, service, windyService) { switchToLoginPage() }
        if (!dialog.showAndGet()) return
        val pipeline = dialog.selectedPipeline ?: return
        val branch = dialog.selectedBranch
        executeAsync({ windyService.runPipeline(pipeline.pipelineId, service.serviceId, branch) }) { success ->
            if (success) {
                WindyNotifier.info(project, "流水线", "[${pipeline.pipelineName}] 已触发运行")
                loadHistoriesFor(service.serviceId)
            } else {
                WindyNotifier.error(project, "流水线", "[${pipeline.pipelineName}] 运行失败")
            }
        }
    }

    private fun openCreateChangeDialog() {
        val service = serviceCombo.selectedItem as? ServiceDto
        if (service == null) {
            WindyNotifier.info(project, "流水线", "请先选择服务")
            return
        }
        val dialog = CreateChangeDialog(project, service, windyService) { switchToLoginPage() }
        if (!dialog.showAndGet()) return
        val request = dialog.request ?: return
        executeAsync({ windyService.createChange(request) }) { branch ->
            if (branch != null) {
                val branchTip = if (branch.isNotBlank()) "，分支 $branch" else ""
                WindyNotifier.info(project, "流水线", "创建变更成功$branchTip")
            } else {
                WindyNotifier.error(project, "流水线", "创建变更失败")
            }
        }
    }

    private fun cancelSelectedHistory() {
        val table = historyTable ?: return
        val row = table.selectedRow
        if (row < 0) {
            WindyNotifier.info(project, "流水线", "请先选择要取消的执行记录")
            return
        }
        val history = historyModel.getRow(table.convertRowIndexToModel(row)) ?: return
        cancelHistoryExecution(history)
    }

    private fun cancelHistoryExecution(history: PipelineHistoryRow) {
        if (history.status != PIPELINE_STATUS_RUNNING) {
            WindyNotifier.info(project, "流水线", "仅运行中的执行记录可以取消")
            return
        }
        val result = Messages.showYesNoDialog(
            project,
            "确认取消执行【${history.pipelineName}】？取消后将停止正在运行的节点。",
            "取消执行",
            "确认取消",
            "再想想",
            Messages.getWarningIcon()
        )
        if (result != Messages.YES) return
        executeAsync({ windyService.cancelPipelineExecution(history.historyId) }) { accepted ->
            if (accepted) {
                WindyNotifier.info(project, "流水线", "已发送取消指令")
            } else {
                WindyNotifier.warn(project, "流水线", "取消指令未被受理，该执行可能已结束")
            }
            loadHistoriesForSelected()
        }
    }

    private fun pipelineStatusName(status: Int?): String = when (status) {
        1 -> "成功"
        2 -> "失败"
        3 -> "超时"
        4 -> "运行中"
        5 -> "忽略失败"
        6 -> "已停止"
        else -> "未执行"
    }

    private fun historyStageText(history: PipelineHistoryDto): String {
        val stageName = history.currentStageName?.takeIf { it.isNotBlank() } ?: return "-"
        val total = history.stageTotal ?: 0
        return if (total > 0) "$stageName (${history.stageDone ?: 0}/$total)" else stageName
    }

    private fun historyDurationText(history: PipelineHistoryDto): String {
        val durationMs = history.duration ?: history.startTime?.let { start ->
            history.endTime?.takeIf { it >= start }?.let { it - start }
        } ?: return "-"
        val seconds = (durationMs / 1000).coerceAtLeast(0)
        return if (seconds < 60) "${seconds}s" else "${seconds / 60}m${seconds % 60}s"
    }

    private fun openNewWorkDialog() {
        val dialog = NewWorkDialog(project, windyService)
        if (!dialog.showAndGet()) return
        val work = dialog.workTask ?: return
        executeAsync({ windyService.createWork(work) }) { success ->
            if (success) {
                WindyNotifier.info(project, "任务", "添加工作项成功")
                refreshKind(ItemKind.WORK)
            } else {
                WindyNotifier.error(project, "任务", "创建工作项失败")
            }
        }
    }

    private fun confirmLogout() {
        val result = Messages.showYesNoDialog(
            project,
            "确定要退出登录吗？",
            "退出登录",
            Messages.getQuestionIcon()
        )
        if (result == Messages.YES) {
            PropertiesComponent.getInstance().setValue(Constants.WINDY_TOKEN_KEY, "")
            switchToLoginPage()
        }
    }

    private fun statusListFor(kind: ItemKind): List<StatusType> = when (kind) {
        ItemKind.DEMAND -> windyService.demandStatusList
        ItemKind.BUG -> windyService.bugStatusList
        ItemKind.WORK -> windyService.workStatusList
    }

    private fun statusNameFor(kind: ItemKind, status: Int): String {
        return statusListFor(kind).firstOrNull { it.value == status }?.statusName ?: "状态 $status"
    }

    private fun uiListener(onLoad: () -> Unit): DataLoadListener = object : DataLoadListener {
        override fun load() {
            SwingUtilities.invokeLater { onLoad() }
        }

        override fun expire() {
            switchToLoginPage()
        }
    }

    private fun <T> executeAsync(task: () -> T, onSuccess: (T) -> Unit) {
        ApplicationManager.getApplication().executeOnPooledThread {
            try {
                val result = task()
                SwingUtilities.invokeLater { onSuccess(result) }
            } catch (e: AuthException) {
                SwingUtilities.invokeLater { switchToLoginPage() }
            } catch (e: Exception) {
                SwingUtilities.invokeLater {
                    WindyNotifier.error(project, "Windy", e.message ?: "请求失败")
                }
            }
        }
    }

    private fun copyToClipboard(value: String) {
        val selection = StringSelection(value)
        Toolkit.getDefaultToolkit().systemClipboard.setContents(selection, selection)
        WindyNotifier.info(project, "复制成功", value)
    }

    private fun switchToLoginPage() {
        SwingUtilities.invokeLater {
            toolWindow.setTitleActions(emptyList())
            val contentManager = toolWindow.contentManager
            val content = contentManager.factory.createContent(
                LoginUIWindow(toolWindow).getContent(),
                null,
                false
            )
            contentManager.removeAllContents(true)
            contentManager.addContent(content)
        }
    }
}

private enum class ItemKind(val title: String) {
    DEMAND("需求"), BUG("缺陷"), WORK("任务")
}

private data class ItemRow(
    val id: String,
    val name: String,
    val status: Int,
    val statusName: String,
    val level: Int = 0,
    val createTime: Long = 0
)

/**
 * 优先级单元格：展示为 高/中/低，携带原始 level 以保证排序符合语义。
 */
private class PriorityCell(private val level: Int) : Comparable<PriorityCell> {
    override fun compareTo(other: PriorityCell): Int {
        val left = if (level in 1..3) level else Int.MAX_VALUE
        val right = if (other.level in 1..3) other.level else Int.MAX_VALUE
        return left.compareTo(right)
    }

    override fun toString(): String = when (level) {
        1 -> "高"
        2 -> "中"
        3 -> "低"
        else -> "-"
    }
}

/**
 * 停滞时间单元格：ageMs 为创建时间到当前的毫秒差，负数表示缺少创建时间；
 * 排序按停滞时长升序，未知值排在最后。
 */
private class StagnationCell(private val ageMs: Long) : Comparable<StagnationCell> {
    override fun compareTo(other: StagnationCell): Int {
        val left = if (ageMs < 0) Long.MAX_VALUE else ageMs
        val right = if (other.ageMs < 0) Long.MAX_VALUE else other.ageMs
        return left.compareTo(right)
    }

    override fun toString(): String = if (ageMs < 0) "-" else stagnationDuration(ageMs)
}

private fun stagnationDuration(diff: Long): String {
    val minute = 60_000L
    val hour = 60 * minute
    val day = 24 * hour
    return when {
        diff < minute -> "刚刚"
        diff < hour -> "${diff / minute} 分钟"
        diff < day -> {
            val hours = diff / hour
            val minutes = (diff % hour) / minute
            if (minutes > 0) "$hours 小时 $minutes 分" else "$hours 小时"
        }
        else -> {
            val days = diff / day
            val hours = (diff % day) / hour
            if (hours > 0) "$days 天 $hours 小时" else "$days 天"
        }
    }
}

private fun formatTimestamp(millis: Long?): String {
    if (millis == null || millis <= 0) return "-"
    return SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.getDefault()).format(Date(millis))
}

private class ItemTableModel(private val kind: ItemKind) : AbstractTableModel() {
    private val columns: Array<String> = when (kind) {
        ItemKind.DEMAND -> arrayOf("需求名称", "状态", "优先级", "创建时间")
        ItemKind.BUG -> arrayOf("缺陷名称", "状态", "优先级", "停滞时间", "创建时间")
        ItemKind.WORK -> arrayOf("状态", "名称", "ID")
    }
    private var rows: List<ItemRow> = emptyList()

    fun setRows(newRows: List<ItemRow>) {
        rows = newRows
        fireTableDataChanged()
    }

    fun getRow(index: Int): ItemRow? = rows.getOrNull(index)

    override fun getRowCount(): Int = rows.size

    override fun getColumnCount(): Int = columns.size

    override fun getColumnName(column: Int): String = columns[column]

    override fun getColumnClass(columnIndex: Int): Class<*> = when (kind) {
        ItemKind.DEMAND -> if (columnIndex == 2) PriorityCell::class.java else String::class.java
        ItemKind.BUG -> when (columnIndex) {
            2 -> PriorityCell::class.java
            3 -> StagnationCell::class.java
            else -> String::class.java
        }
        ItemKind.WORK -> String::class.java
    }

    override fun isCellEditable(rowIndex: Int, columnIndex: Int): Boolean = false

    override fun getValueAt(rowIndex: Int, columnIndex: Int): Any {
        val row = rows[rowIndex]
        return when (kind) {
            ItemKind.DEMAND -> when (columnIndex) {
                0 -> row.name
                1 -> row.statusName
                2 -> PriorityCell(row.level)
                else -> formatTimestamp(row.createTime)
            }
            ItemKind.BUG -> when (columnIndex) {
                0 -> row.name
                1 -> row.statusName
                2 -> PriorityCell(row.level)
                3 -> StagnationCell(
                    if (row.createTime > 0) {
                        (System.currentTimeMillis() - row.createTime).coerceAtLeast(0)
                    } else {
                        -1
                    }
                )
                else -> formatTimestamp(row.createTime)
            }
            ItemKind.WORK -> when (columnIndex) {
                0 -> row.statusName
                1 -> row.name
                else -> row.id
            }
        }
    }
}

private const val PIPELINE_STATUS_RUNNING = 4

private data class PipelineHistoryRow(
    val historyId: String,
    val pipelineId: String,
    val pipelineName: String,
    val branch: String,
    val statusName: String,
    val status: Int,
    val stageText: String,
    val durationText: String,
    val timeText: String
)

private class PipelineHistoryTableModel : AbstractTableModel() {
    private val columns = arrayOf("状态", "流水线", "分支", "阶段", "耗时", "执行时间")
    private var rows: List<PipelineHistoryRow> = emptyList()

    fun setRows(newRows: List<PipelineHistoryRow>) {
        rows = newRows
        fireTableDataChanged()
    }

    fun getRow(index: Int): PipelineHistoryRow? = rows.getOrNull(index)

    override fun getRowCount(): Int = rows.size

    override fun getColumnCount(): Int = columns.size

    override fun getColumnName(column: Int): String = columns[column]

    override fun isCellEditable(rowIndex: Int, columnIndex: Int): Boolean = false

    override fun getValueAt(rowIndex: Int, columnIndex: Int): Any {
        val row = rows[rowIndex]
        return when (columnIndex) {
            0 -> row.statusName
            1 -> row.pipelineName
            2 -> row.branch.ifBlank { "-" }
            3 -> row.stageText
            4 -> row.durationText
            else -> row.timeText
        }
    }
}
