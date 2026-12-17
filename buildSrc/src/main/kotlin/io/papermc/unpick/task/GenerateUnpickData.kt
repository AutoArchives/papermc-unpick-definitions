package io.papermc.unpick.task

import daomephsta.unpick.constantmappers.datadriven.parser.v3.UnpickV3Reader
import daomephsta.unpick.constantmappers.datadriven.parser.v3.UnpickV3Writer
import daomephsta.unpick.constantmappers.datadriven.tree.ForwardingUnpickV3Visitor
import daomephsta.unpick.constantmappers.datadriven.tree.GroupDefinition
import daomephsta.unpick.constantmappers.datadriven.tree.GroupFormat
import org.gradle.api.DefaultTask
import org.gradle.api.file.DirectoryProperty
import org.gradle.api.file.RegularFileProperty
import org.gradle.api.tasks.*
import java.io.File

abstract class GenerateUnpickData : DefaultTask() {

    @get:InputDirectory
    @get:PathSensitive(PathSensitivity.RELATIVE)
    abstract val definitions: DirectoryProperty

    @get:OutputFile
    abstract val output: RegularFileProperty

    @TaskAction
    fun run() {
        val files = mutableListOf<File>()
        files.addAll(definitions.asFileTree.files)
        files.sortBy { file -> file.absoluteFile.relativeTo(definitions.asFile.get()).path }

        val writer = UnpickV3Writer()
        val transformer = object : ForwardingUnpickV3Visitor(writer) {
            override fun visitGroupDefinition(groupDefinition: GroupDefinition) {
                val newGroupDefinition = GroupDefinition.Builder.from(groupDefinition)
                if (groupDefinition.flags() && groupDefinition.format() == null) {
                    newGroupDefinition.format(GroupFormat.HEX)
                }
                super.visitGroupDefinition(newGroupDefinition.build())
            }
        }
        for (file in files) {
            if (!file.name.endsWith(".unpick")) {
                continue
            }

            UnpickV3Reader(file.bufferedReader()).use { reader ->
                reader.accept(transformer)
            }
        }

        output.get().asFile.writeText(writer.output.replace(System.lineSeparator(), "\n"))
    }
}
