package com.archean.demo.stream;

import io.noties.prism4j.annotations.PrismBundle;

@PrismBundle(
        include = {"java", "kotlin", "javascript", "json", "python"},
        grammarLocatorClassName = ".MyGrammarLocator"  // 生成的类名（`.`表示同包）
)
public class AppModule {}