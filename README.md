# Ollama Link

Inline (ghost text) code completion for JetBrains IDEs, served by a local [Ollama](https://ollama.com)
instance. It sends the text before and after the caret to Ollama's `/api/generate` as a
fill-in-the-middle request, so it works in any language and needs no cloud account. In `.odin` files a short Odin example is sent
first, so small models answer in Odin rather than Go.

- Tab accepts the suggestion. Typing again cancels the in-flight request.
- Settings under Tools | Ollama Link: URL, model (picked from the models your Ollama has pulled),
  debounce, max tokens and context size.
- Use a model trained for fill-in-the-middle, such as `qwen2.5-coder`, `starcoder2` or `codegemma`.
- Built and tested against CLion 2026.3.2 (build 263.9005). The inline completion API changes between
  platform releases, so rebuild against a newer IDE before expecting it to load.

## License

MIT, see [LICENSE](LICENSE).

## Build and install

```bash
# JAVA_HOME must be a JDK 21+; CLion's bundled jbr/ works
./gradlew buildPlugin
./gradlew installPlugin -PpluginsDir=~/.local/share/JetBrains/CLion2026.3
```

It compiles against the CLion install at `~/.local/share/JetBrains/Toolbox/apps/clion`. Pass
`-PplatformPath=<ide dir>` to use another. Restart the IDE after installing.
