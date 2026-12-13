---
title: "Loading Grammars"
weight: 1
---

highlighter reads **TextMate grammars** — the `.tmLanguage.json` files that VS Code and TextMate
use to describe a language. Any VS Code-compatible grammar works unchanged.

## Loading a VS Code grammar

Read the grammar file as a string and hand it to `fromJson`:

```scala
val grammarJson = scala.io.Source.fromFile("JavaScript.tmLanguage.json").mkString
val Right(hl)   = Highlighter.fromJson(grammarJson, ClassMode("code-")): @unchecked

println(hl.highlight("const x = 42;"))
```

On Scala.js or Scala Native, load the grammar however that platform reads text — a bundled
resource, an HTTP fetch, a file — and pass the resulting string in the same way.

## Grammars that embed other grammars

A grammar can include another grammar by its scope name — HTML's `<script>` element holds
`{ "include": "source.js" }`. As in VS Code, such an include is resolved against the other
grammars loaded alongside it: hand every highlighter the same `GrammarRegistry`.

```scala
val registry    = GrammarRegistry()
val Right(html) = Highlighter.fromJson(htmlJson, ClassMode("code-"), registry): @unchecked
Highlighter.fromJson(jsJson, ClassMode("code-"), registry)

println(html.highlight("<script>let x = 1</script>"))
```

`fromJson` adds each grammar to the registry. A highlighter resolves its includes on first use,
not when it is made, so the grammars may be loaded in any order. `source.js` includes that
grammar's top-level rules and `source.js#rule` its repository entry `rule`. Inside an included
grammar, `$self` means that grammar and `$base` the outermost one. An include of a grammar the
registry does not have is skipped, and noted in `loadWarnings`.

## Supported grammar features

The grammar engine is a regex state machine, not a flat list of patterns. It supports the
features real-world grammars rely on:

- `match` patterns with a `name` and numbered `captures`.
- `begin`/`end` patterns with `beginCaptures`, `endCaptures`, and nested `patterns`, so a
  construct can span lines (a block comment, a multi-line string).
- `contentName` to scope the region *between* a begin and end separately from the delimiters.
- A `repository` of named rule sets, referenced with `include`.
- `include` references: `#ruleName` for a repository rule, `$self` for the whole grammar,
  `$base` for the outermost grammar, and other grammars by scope name (see above) — recursive
  and cyclic includes, across grammars too, are handled with cycle detection.
- POSIX character classes (`[:alpha:]`, `[:digit:]`, …), translated per platform.

## When a pattern can't compile

A grammar occasionally uses an Oniguruma regex feature that doesn't translate. Rather than fail
the whole grammar, highlighter skips the offending pattern and records a diagnostic:

```scala
val Right(hl) = Highlighter.fromJson(grammarJson): @unchecked
hl.loadWarnings.foreach(println)   // empty when every pattern compiled cleanly
```

The list is collected when the grammar is resolved, on the highlighter's first use, and reading
it again is free. It also names every include skipped because its grammar (or that grammar's
repository entry) is not loaded. Print it once, after every grammar is loaded, to see whether
anything was dropped.
