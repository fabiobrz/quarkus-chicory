# Llama2.c WASM Integration Test

This integration test demonstrates how **Quarkus Chicory** can be used to run WASM-based LLM inference in a Java application.

## Overview

This test showcases:
- **Quarkus Chicory**: Running WASI-compatible WASM modules in Quarkus
- **WASM-based LLM**: Using llama2.c compiled to WASM for text generation
- **CI-Friendly AI**: Lightweight LLM inference suitable for GitHub Actions
- **File System Access**: WASI preopened directories for model loading
- **Command-Line Arguments**: Passing parameters to WASM modules

## Architecture

```
REST Request
    ↓
Llama2cResource (Java)
    ↓
WasmQuarkusContext (Chicory)
    ↓
WASI Runtime (File System + Args)
    ↓
llama2c.wasm (WASM Module)
    ↓
stories15M.bin (15M Parameter Model)
    ↓
Generated Text (via stdout)
```

## Components

### WASM Module
- **llama2c.wasm** (89KB): WASI-compatible WASM binary
- **Source**: [llama2c-web](https://github.com/dmarcos/llama2.c-web)
- **Based on**: [llama2.c](https://github.com/karpathy/llama2.c) by Andrej Karpathy

### Model
- **stories15M.bin** (58MB): 15M parameter Llama 2 model
- **Trained on**: TinyStories dataset
- **Purpose**: Educational, lightweight inference

### Tokenizer
- **tokenizer.bin** (424KB): Required for text tokenization

## API Endpoints

### Health Check
```bash
GET /llama2c/health
```

Returns: `Llama2.c WASM module loaded successfully`

### Text Generation
```bash
POST /llama2c/generate
Content-Type: text/plain
Body: "Once upon a time"

Query Parameters:
- steps: Number of generation steps (default: 256)
- temperature: Sampling temperature (default: 0.8)
```

Returns: Generated text continuation

## Running the Tests

### JVM Mode
```bash
mvn clean test
```

### Native Mode
```bash
mvn clean verify -Dnative
```

## Example Usage

```bash
# Simple generation
curl -X POST http://localhost:8080/llama2c/generate \
  -H "Content-Type: text/plain" \
  -d "Once upon a time" \
  --data-urlencode "steps=50" \
  --data-urlencode "temperature=0.8"

# Health check
curl http://localhost:8080/llama2c/health
```

## Key Implementation Details

### WASI File System Access
The WASM module needs access to the model and tokenizer files. This is achieved using WASI preopened directories:

```java
WasiOptions options = WasiOptions.builder()
    .withDirectory(resourcesPath.toString(), resourcesPath)
    .build();
```

### Command-Line Arguments
llama2.c expects command-line arguments in the format:
```
./run <model.bin> [-t temperature] [-n steps] [-i prompt]
```

These are passed via WASI:
```java
String[] args = new String[] {
    "llama2c.wasm",
    "stories15M.bin",
    "-t", "0.8",
    "-n", "256",
    "-i", "Once upon a time"
};

WasiOptions options = WasiOptions.builder()
    .withArguments(args)
    .build();
```

### Stdout Capture
Generated text is captured from the WASM module's stdout:

```java
ByteArrayOutputStream stdout = new ByteArrayOutputStream();
WasiOptions options = WasiOptions.builder()
    .withStdout(stdout)
    .build();

// After execution
String output = stdout.toString();
```

## Performance Considerations

- **Model Size**: 58MB (CI-friendly)
- **WASM Binary**: 89KB (very lightweight)
- **Inference Speed**: Suitable for CI validation, not production
- **Memory Usage**: ~100MB for model + inference

## Why This Matters

### For CI/CD
- **No External Dependencies**: Everything runs in-process
- **Reproducible**: Same results every time
- **Fast Setup**: No model downloads or API keys
- **Sandboxed**: WASI provides security isolation

### For Development
- **Pattern Demonstration**: Shows Chicory + WASM integration
- **Educational**: Minimal, understandable implementation
- **Extensible**: Easy to swap WASM modules

### For Production
While this specific implementation is educational, the pattern demonstrates:
- How to integrate any WASI-compatible WASM module
- How to provide file system access to WASM
- How to capture WASM output
- How to handle WASM errors

## Future Enhancements

Potential improvements for production use:
1. **Larger Models**: Use quantized models for better quality
2. **Streaming**: Stream generated tokens as they're produced
3. **Caching**: Cache loaded models across requests
4. **LangChain4j Integration**: Add AI orchestration layer
5. **Multiple Models**: Support model selection via API

## References

- [Quarkus Chicory](https://github.com/quarkiverse/quarkus-chicory)
- [llama2.c](https://github.com/karpathy/llama2.c)
- [llama2c-web](https://github.com/dmarcos/llama2.c-web)
- [Chicory WASM Runtime](https://github.com/dylibso/chicory)
- [WASI](https://wasi.dev/)

## License

Apache License 2.0