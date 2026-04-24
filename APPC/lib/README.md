# Bibliotecas Sankhya

Este diretório deve conter os seguintes arquivos JAR necessários para compilação:

- `SankhyaW-extensions.jar` - Extensões do SankhyaW
- `jape.jar` - Java Application Platform Engine
- `mge-modelcore.jar` - Model Core do Sankhya
- `sanutil.jar` - Utilitários Sankhya
- `sanws.jar` - Web Services Sankhya

## Como obter os JARs

Estes arquivos JAR são fornecidos pelo Sankhya e não estão disponíveis no Maven Central. Eles devem ser obtidos:

1. **Do ambiente de desenvolvimento Sankhya instalado localmente** (recomendado)
2. Do diretório de instalação do Sankhya (geralmente em `[INSTALACAO_SANKHYA]/lib/`)
3. Através do suporte técnico Sankhya

## Localização típica dos arquivos

Os arquivos geralmente estão localizados em:
- `[SANKHYA_HOME]/lib/SankhyaW-extensions.jar`
- `[SANKHYA_HOME]/lib/jape.jar`
- `[SANKHYA_HOME]/lib/mge-modelcore.jar`
- `[SANKHYA_HOME]/lib/sanutil.jar`
- `[SANKHYA_HOME]/lib/sanws.jar`

## Copiar manualmente

Se você sabe onde estão os JARs, copie-os manualmente:

```bash
# Exemplo (ajuste o caminho conforme sua instalação)
cp /caminho/para/sankhya/lib/SankhyaW-extensions.jar lib/
cp /caminho/para/sankhya/lib/jape.jar lib/
cp /caminho/para/sankhya/lib/mge-modelcore.jar lib/
cp /caminho/para/sankhya/lib/sanutil.jar lib/
cp /caminho/para/sankhya/lib/sanws.jar lib/
```

## Status Atual

✅ **JARs instalados e funcionando**

Os JARs foram copiados do projeto P&D e estão disponíveis neste diretório. O projeto está totalmente funcional e pode ser compilado com sucesso.

## Nota Importante

⚠️ **Os JARs são necessários para compilação completa do projeto.**

Se os JARs forem removidos ou substituídos, você **DEVE** copiar os JARs reais do Sankhya para este diretório antes de executar `mvn clean package install`.

