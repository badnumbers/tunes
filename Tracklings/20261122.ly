\version "2.20.0"
\language "english"

\header {
  title = "20261122"
  subtitle = "G♭"
}

\markup "JP-08 Sparkly Jupiter pad"

\new GrandStaff <<
  \new Staff \with { instrumentName = "JX-03" } \relative c'' {
    \time 4/4
    \key gf \major
     <bf gf'>1 | % 1
     <af f'>1 | % 2
     <gf ef'>1 | % 3
     <ef df'>1 | % 4
  }
   \new Staff \with { instrumentName = "JX-03" } \relative c' {
    \time 4/4
    \key gf \major
    \clef bass
    af2 bf | % 1
    gf ef | % 2
    df af' | % 3
    gf1 | % 4
  }
>>