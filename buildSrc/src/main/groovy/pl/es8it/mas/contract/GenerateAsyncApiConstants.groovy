package pl.es8it.mas.contract

import org.gradle.api.DefaultTask
import org.gradle.api.file.DirectoryProperty
import org.gradle.api.file.RegularFileProperty
import org.gradle.api.provider.Property
import org.gradle.api.tasks.Input
import org.gradle.api.tasks.InputFile
import org.gradle.api.tasks.OutputDirectory
import org.gradle.api.tasks.TaskAction
import org.yaml.snakeyaml.Yaml

abstract class GenerateAsyncApiConstants extends DefaultTask {

    @InputFile
    abstract RegularFileProperty getSpec()

    @Input
    abstract Property<String> getPackageName()

    @Input
    abstract Property<String> getPrefix()

    @OutputDirectory
    abstract DirectoryProperty getOutputDir()

    @TaskAction
    void generate() {
        Map asyncApi = new Yaml().load(spec.get().asFile.text)
        Map channels = asyncApi.channels
        Map messages = asyncApi.components.messages

        def topics = [EXCHANGE: channels.values().first().bindings.amqp.exchange.name]
        channels.each { id, channel -> topics[constantName(id)] = channel.address.replace('/', '.') }

        def messageTypes = [:]
        messages.each { id, message -> messageTypes[constantName(id)] = message.name }

        write("${prefix.get()}Topics", topics)
        write("${prefix.get()}MessageTypes", messageTypes)
    }

    void write(String className, Map constants) {
        def fields = constants.collect { name, value -> "    public static final String ${name} = \"${value}\";" }
        def source = """\
            |package ${packageName.get()};
            |
            |public final class ${className} {
            |
            |${fields.join('\n')}
            |
            |    private ${className}() {
            |    }
            |}
            |""".stripMargin()
        def file = outputDir.file("${packageName.get().replace('.', '/')}/${className}.java").get().asFile
        file.parentFile.mkdirs()
        file.text = source
    }

    static String constantName(String id) {
        id.replaceAll(/([a-z])([A-Z])/, '$1_$2').toUpperCase()
    }
}
