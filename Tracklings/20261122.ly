\version "2.20.0"
\language "english"

\header {
  title = "20261122"
  subtitle = "G♭"
}

\markup "JP-08 Sparkly Jupiter pad"

\new GrandStaff <<
  \new Staff \with { instrumentName = "JP-08" } \relative c'' {
    \time 4/4
    \key gf \major
     <bf gf'>1 | % 1
     <af f'>1 | % 2
     <gf ef'>1 | % 3
     <ef df'>1 | % 4
  }
   \new Staff \with { instrumentName = "JP-08" } \relative c' {
    \time 4/4
    \key gf \major
    \clef bass
    af2 bf | % 1
    gf ef | % 2
    df af' | % 3
    gf1 | % 4
  }
>>

\markup "Prophet U2 Propheteering and TB-03"

\new GrandStaff <<
  \new Staff \with { instrumentName = "REV2" } \relative c''' {
    \time 4/4
    \key f \major
    \clef "treble^(8)" % Notes are an octave higher
     bf'8 d, bf' d, bf' d, bf' d, | % 1
     a' c, a' c, a' c, a' c, | % 2
     c' ef, c' ef, c' ef, c' ef, | % 3
     g bf, g' bf, g' bf, g' bf, | % 4
     fs' a, fs' a, fs' a, fs' a, | % 5
     g' bf, g' bf, g' bf, g' bf, | % 6
     a' c, a' c, a' c, a' c, | % 7
     \time 2/4
     a' c, a' c, | % 8
  }
  \new Staff \with { instrumentName = "TB-03" } \relative c, {
    \time 4/4
    \key f \major
    \clef "bass_(8)" % Notes are an octave lower
     c,8 a' c, a' c, a' c, a' | % 1
     e c' e, c' e, c' e, c' | % 2
     g d' g, d' g, d' g, d' | % 3
     a f' a, f' a, f' a, f' | % 4
     e, cs' e, cs' e, cs' e, cs' | % 5
     g d' g, d' g, d' g, d' | % 6
     a g' a, g' a, g' a, g' | % 7
     \time 2/4
     a, g' a, g' | % 8
  }
>>