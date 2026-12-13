package io.github.edadma.highlighter

import zio.json.*

import scala.collection.mutable

/** The grammars a set of highlighters may include from one another, by scope name — VS Code's grammar registry.
  * A grammar holding `{ "include": "source.x" }` is highlighted with `source.x`'s rules there when a grammar with
  * that `scopeName` is in the registry its highlighter was given.
  *
  * A highlighter resolves its includes on first use, not when it is made, so grammars may be added in any order:
  * add every grammar, then highlight. */
final class GrammarRegistry:
  private val byScope = mutable.LinkedHashMap[String, Grammar]()

  /** Add `grammar` under its `scopeName`, replacing any grammar already there. */
  def add(grammar: Grammar): Unit = byScope(grammar.scopeName) = grammar

  /** Parse a grammar and add it; a `Left` carries the parse error, and nothing is added. */
  def addJson(json: String): Either[String, Grammar] =
    json.fromJson[Grammar].map { g =>
      add(g)
      g
    }

  /** The grammar with this scope name, if one has been added. */
  def grammar(scopeName: String): Option[Grammar] = byScope.get(scopeName)

  /** The scope names of every grammar added, in the order they were first added. */
  def scopeNames: List[String] = byScope.keys.toList
