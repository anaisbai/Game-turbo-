# Game Turbo
Aplicativo Android independente, com foco inicial em Motorola Moto G20.

## Primeira versão
- Aba flutuante arrastável sobre outros aplicativos.
- Painel de atalhos para aplicativos instalados.
- Medição aproximada de latência até 1.1.1.1 (não é o ping interno do Free Fire).
- Uso de memória do próprio Game Turbo.

## Limitações
O Android comum não oferece API pública confiável para ler o FPS interno de qualquer jogo nem para forçar otimizações de CPU/GPU. Por isso, esta versão não inventa FPS nem promete ganhos. Abrir outro aplicativo pode enviar o jogo para segundo plano; janelas flutuantes dependem do sistema e do aplicativo.

## Compilar
O GitHub Actions gera `Game-Turbo-debug.apk` em cada push e manualmente em Actions.
