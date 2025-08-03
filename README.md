# Ignite Processor

Concurrent gRPC Server with job orchestration and text extraction. This service can be deployed in two different text-extraction modes: 
- Document-based 
- OCR-based

The OCR mode is enabled by setting the environment variable `OCR_MODE=true`

### Local Development

1. Create a token that has Github Packages read permissions to use internal dependencies from GitHub Packages:
```xml
<!-- ~/.m2/settings.xml -->
<settings>
  <servers>
    <server>
      <id>github</id>
      <username>GITHUB_USERNAME</username>
      <password>GITHUB_TOKEN</password>
    </server>
  </servers>
</settings>
```
2. Run `./scripts/start-ignite.sh` and resolve any missing prerequisites to run locally.
3. Test service with `./scripts/test-ignite.sh data/pdf/test.pdf --profile dev`

See [LOCAL.md](Local.md) for more information on local development and testing.
