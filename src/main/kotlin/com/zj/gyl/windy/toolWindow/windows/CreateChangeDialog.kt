package com.zj.gyl.windy.toolWindow.windows

import com.intellij.openapi.project.Project
import com.intellij.openapi.ui.ComboBox
import com.intellij.openapi.ui.DialogWrapper
import com.intellij.openapi.ui.ValidationInfo
import com.intellij.ui.components.JBLabel
import com.intellij.ui.components.JBScrollPane
import com.intellij.ui.components.JBTextArea
import com.intellij.ui.components.JBTextField
import com.intellij.ui.dsl.builder.Align
import com.intellij.ui.dsl.builder.panel
import com.intellij.util.ui.JBUI
import com.intellij.util.ui.UIUtil
import com.zj.gyl.windy.services.DataLoadListener
import com.zj.gyl.windy.services.WindyApplicationService
import com.zj.gyl.windy.services.entity.CodeChangeCreateRequest
import com.zj.gyl.windy.services.entity.ServiceDto
import java.awt.BorderLayout
import java.awt.CardLayout
import java.awt.Dimension
import java.awt.FlowLayout
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import javax.swing.ButtonGroup
import javax.swing.JComponent
import javax.swing.JPanel
import javax.swing.JRadioButton
import javax.swing.SwingUtilities
import javax.swing.event.DocumentEvent
import javax.swing.event.DocumentListener
import kotlin.random.Random

/**
 * 创建代码变更对话框：在已选服务下填写变更信息，
 * 支持「固定前缀 + 自定义后缀」自动建分支与使用仓库已有分支两种方式，
 * 并可关联需求 / 缺陷 / 工作项（来自已加载的列表）。
 */
class CreateChangeDialog(
    project: Project,
    private val service: ServiceDto,
    private val windyService: WindyApplicationService,
    private val onAuthExpired: () -> Unit
) : DialogWrapper(project) {

    private val nameField = JBTextField()
    private val descArea = JBTextArea(4, 32)
    private val prefixRadio = JRadioButton("固定前缀 + 自定义", true)
    private val customRadio = JRadioButton("使用自定义分支")
    private val modeGroup = ButtonGroup()
    private val suffixField = JBTextField(generateBranchSuffix())
    private val previewLabel = JBLabel()
    private val branchCombo = ComboBox<String>(emptyArray()).apply {
        isEditable = true
        maximumRowCount = 20
    }
    private val relationTypeCombo = ComboBox<RelationTypeOption>(RELATION_TYPES.toTypedArray())
    private val relationCombo = ComboBox<RelationOption>(emptyArray())
    private lateinit var branchCards: JPanel

    var request: CodeChangeCreateRequest? = null
        private set

    init {
        title = "创建变更"
        setOKButtonText("创建")
        setCancelButtonText("取消")
        modeGroup.add(prefixRadio)
        modeGroup.add(customRadio)
        prefixRadio.addActionListener { updateBranchMode() }
        customRadio.addActionListener { updateBranchMode() }
        suffixField.document.addDocumentListener(object : DocumentListener {
            override fun insertUpdate(e: DocumentEvent) = updatePreview()

            override fun removeUpdate(e: DocumentEvent) = updatePreview()

            override fun changedUpdate(e: DocumentEvent) = updatePreview()
        })
        relationTypeCombo.addActionListener { loadRelationOptions() }
        init()
        updateBranchMode()
        loadRelationOptions()
        loadBranches()
    }

    override fun createCenterPanel(): JComponent {
        val fieldWidth = JBUI.scale(360)
        val radioPanel = JPanel(FlowLayout(FlowLayout.LEFT, 0, 0)).apply {
            isOpaque = false
            add(prefixRadio)
            add(JPanel().apply {
                isOpaque = false
                preferredSize = Dimension(JBUI.scale(12), 0)
            })
            add(customRadio)
        }
        branchCards = JPanel(CardLayout()).apply {
            isOpaque = false
            add(createPrefixBranchPanel(), BRANCH_MODE_PREFIX)
            add(JPanel(BorderLayout()).apply {
                isOpaque = false
                add(branchCombo, BorderLayout.NORTH)
            }, BRANCH_MODE_CUSTOM)
        }
        return panel {
            row("服务") {
                cell(JBLabel(service.serviceName))
            }
            row("变更名称") {
                cell(nameField).align(Align.FILL)
            }
            row("变更描述") {
                cell(JBScrollPane(descArea).apply {
                    preferredSize = Dimension(fieldWidth, JBUI.scale(76))
                })
            }
            row("分支来源") {
                cell(radioPanel)
            }
            row("分支") {
                cell(branchCards).align(Align.FILL)
            }
            row("关联对象") {
                cell(relationTypeCombo)
                cell(relationCombo).align(Align.FILL)
            }
            row {
                comment("关联对象可选，列表来自当前已加载的需求 / 缺陷 / 工作项")
            }
        }
    }

    private fun createPrefixBranchPanel(): JPanel {
        return JPanel(BorderLayout(0, JBUI.scale(4))).apply {
            isOpaque = false
            add(JPanel(BorderLayout(JBUI.scale(6), 0)).apply {
                isOpaque = false
                add(JBLabel(BRANCH_PREFIX).apply { foreground = UIUtil.getContextHelpForeground() }, BorderLayout.WEST)
                add(suffixField, BorderLayout.CENTER)
            }, BorderLayout.NORTH)
            add(previewLabel, BorderLayout.SOUTH)
        }
    }

    private fun updateBranchMode() {
        if (!::branchCards.isInitialized) return
        (branchCards.layout as? CardLayout)?.show(
            branchCards,
            if (prefixRadio.isSelected) BRANCH_MODE_PREFIX else BRANCH_MODE_CUSTOM
        )
        updatePreview()
    }

    private fun updatePreview() {
        val suffix = suffixField.text.trim()
        previewLabel.foreground = UIUtil.getContextHelpForeground()
        previewLabel.text = if (suffix.isEmpty()) {
            "实际分支名：${BRANCH_PREFIX}…（保存后自动创建）"
        } else {
            "实际分支名：$BRANCH_PREFIX$suffix（不存在时自动创建）"
        }
    }

    private fun loadBranches() {
        windyService.asyncPipelineBranches(service.serviceId, object : DataLoadListener {
            override fun load() {
                SwingUtilities.invokeLater {
                    val branches = windyService.branchList.orEmpty()
                    branchCombo.removeAllItems()
                    branches.forEach { branchCombo.addItem(it) }
                    branchCombo.selectedIndex = -1
                    branchCombo.editor.item = ""
                }
            }

            override fun expire() = handleExpire()
        })
    }

    private fun loadRelationOptions() {
        val type = (relationTypeCombo.selectedItem as? RelationTypeOption)?.value ?: 1
        val options = mutableListOf(RelationOption(type, "", ""))
        when (type) {
            1 -> windyService.demandPage?.getList().orEmpty().forEach {
                options.add(RelationOption(1, it.demandId, it.demandName))
            }
            2 -> windyService.bugPage?.getList().orEmpty().forEach {
                options.add(RelationOption(2, it.bugId, it.bugName))
            }
            else -> windyService.workPage?.getList().orEmpty().forEach {
                options.add(RelationOption(3, it.taskId, it.taskName))
            }
        }
        relationCombo.removeAllItems()
        options.forEach { relationCombo.addItem(it) }
        relationCombo.selectedItem = options.first()
    }

    private fun handleExpire() {
        SwingUtilities.invokeLater {
            if (isShowing) {
                close(CANCEL_EXIT_CODE)
            } else {
                dispose()
            }
            onAuthExpired()
        }
    }

    private fun selectedCustomBranch(): String {
        val editorValue = branchCombo.editor?.item as? String
        val value = editorValue ?: branchCombo.selectedItem as? String
        return value?.trim().orEmpty()
    }

    private fun currentBranch(): String = if (prefixRadio.isSelected) {
        BRANCH_PREFIX + suffixField.text.trim()
    } else {
        selectedCustomBranch()
    }

    override fun doValidate(): ValidationInfo? {
        if (nameField.text.trim().isEmpty()) {
            return ValidationInfo("请输入变更名称", nameField)
        }
        if (prefixRadio.isSelected) {
            if (suffixField.text.trim().isEmpty()) {
                return ValidationInfo("请输入分支后缀", suffixField)
            }
            if (!isValidBranchName(currentBranch())) {
                return ValidationInfo("分支名包含不支持的字符，请检查后缀", suffixField)
            }
        } else {
            val branch = selectedCustomBranch()
            if (branch.isEmpty()) {
                return ValidationInfo("请选择或输入分支名称", branchCombo)
            }
            if (!isValidBranchName(branch)) {
                return ValidationInfo("分支名不符合 Git 命名规范，请检查", branchCombo)
            }
        }
        return null
    }

    override fun doOKAction() {
        val relation = relationCombo.selectedItem as? RelationOption ?: RelationOption(1, "", "")
        val relationType = (relationTypeCombo.selectedItem as? RelationTypeOption)?.value
            ?: relation.type
        request = CodeChangeCreateRequest(
            changeName = nameField.text.trim(),
            changeDesc = descArea.text.trim(),
            branchType = if (prefixRadio.isSelected) BRANCH_TYPE_DEFAULT else BRANCH_TYPE_CUSTOM,
            changeBranch = currentBranch(),
            relationType = relationType,
            relationId = relation.id,
            relationName = relation.name,
            serviceId = service.serviceId
        )
        super.doOKAction()
    }

    private data class RelationTypeOption(val value: Int, val label: String) {
        override fun toString(): String = label
    }

    private data class RelationOption(val type: Int, val id: String, val name: String) {
        override fun toString(): String = if (id.isBlank()) "（不关联）" else "$name  #$id"
    }

    companion object {
        private const val BRANCH_PREFIX = "develop_"
        private const val BRANCH_TYPE_DEFAULT = "default"
        private const val BRANCH_TYPE_CUSTOM = "custom"
        private const val BRANCH_MODE_PREFIX = "prefix"
        private const val BRANCH_MODE_CUSTOM = "custom"
        private const val RANDOM_CHARS = "ABCDEFGHJKMNPQRSTWXYZabcdefhijkmnprstwxyz2345678"

        private val RELATION_TYPES = listOf(
            RelationTypeOption(1, "需求"),
            RelationTypeOption(2, "缺陷"),
            RelationTypeOption(3, "工作项")
        )

        private fun generateBranchSuffix(): String {
            val date = SimpleDateFormat("yyyyMMdd", Locale.getDefault()).format(Date())
            val random = buildString(6) {
                repeat(6) { append(RANDOM_CHARS[Random.nextInt(RANDOM_CHARS.length)]) }
            }
            return "${date}_$random"
        }

        private fun isValidBranchName(name: String): Boolean {
            if (name.isEmpty()) return false
            if (name.any { it.isWhitespace() }) return false
            if (name.any { it in "~^:?*[\\" }) return false
            if (name.contains("..") || name.contains("@{")) return false
            if (name.contains("//")) return false
            if (name.startsWith("/") || name.endsWith("/") || name.endsWith(".")) return false
            if (name.endsWith(".lock")) return false
            return true
        }
    }
}
