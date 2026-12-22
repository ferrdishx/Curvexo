<p align="center">
  <img src="artwork/banner.webp" alt="Curvexo: movimento do launcher, do seu jeito." width="100%">
</p>

<p align="center">
  <img src="https://img.shields.io/badge/version-1.1.0-a6ebd5?style=for-the-badge" alt="Versão 1.1.0">
  <img src="https://img.shields.io/badge/Android-15-b9c9ff?style=for-the-badge&logo=android&logoColor=white" alt="Android 15">
  <img src="https://img.shields.io/badge/Vector-Xposed-cfb8f7?style=for-the-badge" alt="Vector Xposed">
</p>

<h1 align="center">Curvexo</h1>
<p align="center"><b>Movimento do launcher, do seu jeito.</b><br>
Ajuste as animações de abrir apps e voltar para a tela inicial, com prévias ao vivo e interface Material 3 Expressive.</p>

<p align="center">
  <a href="https://github.com/ferrdishx/Curvexo/releases">Baixar o APK mais recente</a>
  ·
  <a href="README.md">Read in English</a>
</p>

## Capturas de tela

<p align="center">
  <img src="artwork/screenshots/home.png" alt="Tela inicial do Curvexo com o hook confirmado" width="280">
</p>

<table align="center">
  <tr>
    <td align="center"><img src="artwork/screenshots/gestures.gif" alt="Prévia de gestos comparando a referência com o ajuste personalizado" width="260"><br><sub>Prévia de gestos</sub></td>
    <td align="center"><img src="artwork/screenshots/opening-curve.gif" alt="Editor da curva de abertura com pontos de controle Bézier" width="260"><br><sub>Editor da curva de abertura</sub></td>
    <td align="center"><img src="artwork/screenshots/wallpaper-motion.gif" alt="Configurações de movimento do papel de parede com prévia simulada" width="260"><br><sub>Movimento do papel de parede (prévia simulada)</sub></td>
  </tr>
</table>

## Visão geral

O Curvexo permite controlar o tempo, as curvas e a resposta de mola das animações do launcher. Comece com um preset, compare com a prévia de referência e depois ajuste os controles individualmente até ficar do jeito que você prefere.

**A versão 1.1.0 adiciona presets de estilo completos** (veja abaixo), sobre a primeira versão estável 1.0.0. A configuração suportada é Android 15 com Trebuchet no LineageOS 22.2 e Vector. Outros launchers podem expor detalhes internos de animação diferentes.

## Recursos

### Transições personalizáveis

| Área | O que você pode ajustar |
| --- | --- |
| Abertura | Duração e um editor visual de Bézier cúbica |
| Voltar para a tela inicial | Amortecimento e rigidez horizontal e vertical |
| Escala ao voltar | Amortecimento e rigidez da escala |
| Rastreamento | Âncora automática, no topo, no centro ou na base |
| Transparência da janela | Conclusão do fade e sua própria curva Bézier |
| Resposta ao gesto | Rigidez da mola conforme a velocidade do gesto |
| Papel de parede | Intensidade do zoom, curva do zoom, sobrescrita da duração da abertura do fundo e intensidade do blur |

### Presets de estilo (novidade na 1.1.0)

Estilos completos inspirados em outros sistemas — um toque ajusta juntos duração e curva de abertura, molas de retorno, resposta ao gesto, transparência da janela, âncora de rastreamento e zoom/blur do papel de parede:

- **One UI 9** — inspirado na One UI 9: abertura rápida e composta, pouso elegante e bem amortecido, com papel de parede discreto.
- **HyperOS 4** — inspirado no HyperOS 4: expansão vítrea e teatral, zoom e blur fortes no papel de parede e leve overshoot no retorno.
- **iOS 27** — inspirado no iOS 27: mola física sem bounce, acomodação longa e suave, com papel de parede sutil.
- **OriginOS** — inspirado no OriginOS: fluido, no estilo iOS, mas mais elástico, com papel de parede médio-forte.

Esses estilos reproduzem o caráter de cada sistema dentro do que os hooks do Trebuchet controlam (tempo, curvas, molas, transparência e papel de parede); efeitos nativos como vidro líquido ou ripple de digital não são recriados. Os nomes são usados de forma descritiva — o Curvexo não é afiliado à Samsung, Xiaomi, Apple ou vivo.

O **Surpreenda-me** gera um estilo aleatório dentro de faixas seguras. Salve como preset se gostar.

### Perfis e comparações ao vivo

Escolha **Classic**, **Elegance**, **Dynamic** ou **Sweet**, separadamente para as animações de abertura e de retorno. Use o controle de ritmo para ajustes rápidos e a configuração avançada para controle preciso.

A prévia pode mostrar abertura, retorno para a tela inicial ou o ciclo completo. A referência e o seu ajuste aparecem lado a lado.

### Presets salvos e backup

Salve, aplique, renomeie e duplique presets personalizados. Exporte as configurações de animação em JSON e importe depois em **Backup e restauração**.

Desde a 1.1.0, os presets salvos também podem ser exportados e importados como um **pacote de presets** compartilhável em **Presets salvos**; a importação mescla o pacote à sua coleção sem sobrescrever presets existentes.

O backup em JSON contém os controles de animação, a opção de transparência e a âncora de rastreamento. As preferências de aparência continuam apenas no app.

### Interface

- Temas claro, escuro e do sistema.
- Cores dinâmicas do Android ou a paleta do Curvexo.
- Contraste de texto maior.
- Intensidade das animações da interface e rolagem elástica.
- Prévias automáticas, reprodução ao toque ou pausada.
- Inglês, português e opção de idioma do sistema.
- Página Sobre animada, com o ícone oficial e o perfil do criador.

### Diagnóstico

O card de status na tela inicial mostra o callback confirmado do launcher e a última operação confirmada de abertura ou retorno. O diagnóstico inclui o launcher detectado, a versão do Android e a disponibilidade atual de blur do sistema. Exporte um relatório em texto ao investigar um problema.

## Compatibilidade

| Requisito | Configuração suportada |
| --- | --- |
| Android | Android 15, API 35, para os hooks do launcher. O app em si exige Android 12 (API 31) ou superior. |
| Launcher | Trebuchet / Quickstep |
| Framework de hook | Vector com suporte à API Xposed legada |
| Escopo | `com.android.launcher3` ou `org.lineageos.trebuchet` |
| Root | Uma instalação funcional do Vector com root |
| Dispositivo usado nos testes | Samsung Galaxy S9 SM-G9600, LineageOS 22.2 |

> **O blur do papel de parede depende da sua ROM.** O SurfaceFlinger precisa suportar blur de fundo e o sistema precisa estar com ele ativado. Um hook bem-sucedido não garante que todas as transições do launcher mostrem uma camada de blur visível. A prévia do papel de parede dentro do Curvexo é simulada.

## Limitações conhecidas

- Testado apenas em um dispositivo (Galaxy S9, LineageOS 22.2). O comportamento em outros aparelhos e ROMs não é garantido.
- Os hooks do launcher são restritos ao Android 15 e aos nomes de pacote suportados. Outros launchers podem usar detalhes internos de animação diferentes.
- A prévia do papel de parede é uma simulação, não uma captura real do seu papel de parede.

## Instalação

1. Baixe o APK na [página de Releases](https://github.com/ferrdishx/Curvexo/releases) e instale.
2. Ative o Curvexo no Vector e selecione o seu launcher Trebuchet como escopo.
3. Reinicie o launcher para que o Vector carregue o módulo no processo.
4. Abra o Curvexo e ative **Apply to launcher** (Aplicar ao launcher).
5. Abra um app pela tela inicial e volte para a tela inicial.
6. Confira a confirmação na tela inicial do Curvexo e comece a ajustar em **Gestos**.

A maioria das configurações é lida pelos hooks durante as operações do launcher. Depois de substituir o APK do módulo, reinicie o launcher para carregar o código atualizado.

### Atualizando a partir de uma beta

A versão 1.1.0 mantém o nome de pacote `com.motionlab.tuning` e a mesma chave de assinatura da 1.0.0 (em uso desde a Beta 13), então o APK assinado da 1.1.0 atualiza diretamente a 1.0.0 — e as Betas 13, 14 e 15 — sem precisar desinstalar.

Betas anteriores usaram outra chave. Exporte as suas configurações de animação antes de desinstalar uma versão antiga, instale a versão atual e importe o backup.

> **Aviso:** o Curvexo é um módulo de root que altera o comportamento do launcher. Faça backup das suas configurações antes de instalar ou atualizar, e use por sua conta e risco.

## Navegação

- **Início** mostra o status do launcher, os perfis ativos e atalhos.
- **Gestos** reúne as prévias, os perfis e os controles de ritmo.
- **Ajuste avançado** abre as páginas de movimento, escala, curva de abertura, transparência e papel de parede.
- **Configurações** contém aparência, movimento da interface, idioma, diagnóstico e Sobre.

## Compilar a partir do código-fonte

Use JDK 17, Gradle 8.13, Android SDK Platform 36 e Build Tools 35.0.0. O app tem como alvo o Android 15.

Use o wrapper incluído ou um Gradle 8.13 instalado:

```sh
./gradlew assembleDebug -PxposedApiJar=libs/xposed-api-82.jar
```

Para compilar uma versão de release assinada, forneça as suas propriedades de assinatura:

```sh
./gradlew assembleRelease \
  -PxposedApiJar=libs/xposed-api-82.jar \
  -PcurvexoSigningStore=/caminho/absoluto/para/sua-chave.p12 \
  -PcurvexoSigningAlias=seu-alias \
  -PcurvexoSigningPassword=sua-senha
```

Guarde as senhas de assinatura em propriedades privadas do Gradle no desenvolvimento do dia a dia. O pacote do código-fonte não inclui a chave privada de release. Uma chave gerada localmente produz uma assinatura de APK diferente.

## Assets da marca

- [Ícone oficial, SVG](artwork/curvexo.svg)
- [Banner oficial](artwork/banner.webp)

O ícone adaptativo do Android também inclui uma camada monocromática para ícones temáticos.

## Créditos

Criado por **ferrdishx · feerd**.

Feito com AndroidX, Jetpack Compose, Material 3 e a API Xposed. As referências de interface e movimento incluem Material 3 Expressive, Home Up e Pixel Launcher Enhanced.

Componentes de terceiros mantêm as suas respectivas licenças. Uma licença para o próprio Curvexo ainda não foi escolhida.

<p align="center">
  <a href="https://github.com/ferrdishx">Perfil no GitHub</a>
</p>
