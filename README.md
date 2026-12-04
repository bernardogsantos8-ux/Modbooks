# Custom Book (Forge 1.20.1 / 47.x)

Build: `./gradlew build` (JDK 17). Copie `gradlew`, `gradlew.bat` e a pasta `gradle/`
do MDK oficial 1.20.1 (files.minecraftforge.net) se o wrapper não estiver presente.
Teste: `./gradlew runClient`. O jar sai em build/libs/.

Uso no jogo:
  /custombook give <jogador> exemplo
  Clique direito com o livro na mão para abrir.

Livros: data/<namespace>/custombooks/<nome>.json (edite e use /reload).
