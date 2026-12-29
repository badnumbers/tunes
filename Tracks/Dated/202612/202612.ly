\version "2.20.0"
\language "english"

\header {
  title = "202612"
  subtitle = "B♭"
}

\markup "Prophet U2 Propheteering and Hydrasynth H003 Bin Pad BN"

\new GrandStaff <<
  \new Staff \with { instrumentName = "Hydrasynth" } \relative c'' {
    \time 4/4
    \key f \major
    f1~ | % 1
    f1 | % 2
    e1~ | % 3
    e1 | % 4
    d1~ | % 5
    d1 | % 6
  }
  \new Staff \with { instrumentName = "Hydrasynth" } \relative c {
    \time 4/4
    \key f \major
    \clef bass
    d1~ | % 1
    d1 | % 2
    c1~ | % 3
    c1 | % 4
    bf1~ | % 5
    bf1 | % 6
  }
  \new Staff \with { instrumentName = "REV2" } \relative c''' {
    \time 4/4
    \key f \major
    r1 | % 1
    r1 | % 2
    r1 | % 3
    r1 | % 4
    r4 d8 f, d' f, r8 c'8~ | % 5
    c8 f, r bf4 a8 f4 | % 6
    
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