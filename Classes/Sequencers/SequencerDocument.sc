SequencerDocument {

	classvar prAddMidiSequenceRegexp = "Seq\\(\\)\\.addMidiSequence";
	classvar prArrangeRegexp = "Seq\\(\\)\\.arrange";
	classvar prComposeRegexp = "Seq\\(\\)\\.compose";
	classvar prQueueRegexp = "Seq\\(\\)\\.queue";
	classvar prSectionNames = #["setup", "note patterns", "composed patterns", "queue", "fx"];
	classvar prSetFxChainRegexp = "Seq\\(\\)\\.setFxChain";
	classvar prTempoRegexp = "Seq\\(\\)\\.tempo_";

	var prDocument;

	init {
		|document|
		prDocument = document;
	}

	insertPattern {
		|string|
		var next, text;
		Validator.validateMethodParameterType(string, String, "string", "SequencerDocument", "insertPattern");
		text = prDocument.getText ? "";
		next = this.class.prTextWithPattern(text, "note patterns", string);
		if (next != text, {
			prDocument.selectRange(0, text.size);
			prDocument.selectedString_(next);
		});
		^this;
	}

	*new {
		|document|
		Validator.validateMethodParameterType(document, Document, "document", "SequencerDocument", "new");
		^super.new.init(document);
	}

	*prAdjacentSectionName {
		|name, offset|
		var index;
		index = prSectionNames.indexOfEqual(name);
		if (index.isNil, { ^nil });
		index = index + offset;
		if ((index < 0) or: { index >= prSectionNames.size }, { ^nil });
		^prSectionNames[index];
	}

	*prArrangeCall {
		|origins|
		var keys, lines;
		keys = origins.keys.asArray.sort({
			|a, b|
			a.asString < b.asString
		});
		if (keys.size == 0, {
			^"Seq().arrange(());";
		});
		lines = keys.collect({
			|key|
			var point;
			point = origins[key];
			"\t" ++ this.prSymbolText(key) ++ ": " ++ point.x.asInteger ++ "@" ++ point.y.asInteger
		});
		^"Seq().arrange((\n" ++ lines.join(",\n") ++ "\n));";
	}

	*prArrangeCallRange {
		|text|
		var end, matches, start;
		if (text.isNil || { text.size == 0 }, { ^nil });
		matches = text.findRegexp(prArrangeRegexp);
		if (matches.isNil || { matches.size == 0 }, { ^nil });
		start = matches.last[0];
		end = this.prEndOfCall(text, start + matches.last[1].size);
		^[start, end];
	}

	*prArrangeTrailer {
		|call|
		^"// arranger layout\n(\n" ++ call ++ "\n)\n";
	}

	*prCallMatches {
		|text|
		var matches;
		matches = [];
		if (text.isNil or: { text.size == 0 }, { ^matches });
		[prAddMidiSequenceRegexp, prComposeRegexp].do({
			|regexp|
			var found;
			found = text.findRegexp(regexp);
			if (found.notNil, {
				found.do({
					|match|
					matches = matches.add(match);
				});
			});
		});
		^matches.sort({
			|a, b|
			a[0] < b[0]
		});
	}

	*prChoiceRange {
		|text, id, index, count|
		var call, ranges;
		call = this.prPatternCallRange(text, id);
		if (call.isNil, { ^nil });
		ranges = this.prPrandRanges(text, call[0], call[1]);
		if (ranges.size != count, { ^nil });
		^ranges[index];
	}

	*prEndOfCall {
		|text, index|
		var bracketIndent, ch, inComment, inMultiLineComment, inSingleLineComment, lastIndex, prev;
		lastIndex = text.size - 1;
		bracketIndent = 0;
		inSingleLineComment = false;
		inMultiLineComment = false;

		while ({ index <= lastIndex }, {
			ch = text[index];
			prev = if (index > 0, { text[index - 1] }, { nil });

			if (inSingleLineComment && { ch == $\n }, {
				inSingleLineComment = false;
			});

			if (inMultiLineComment && { prev == $* } && { ch == $/ }, {
				inMultiLineComment = false;
				index = index + 1;
			}, {
				if (inSingleLineComment.not && { inMultiLineComment.not }, {
					if (prev.notNil && { prev == $/ } && { ch == $/ }, {
						inSingleLineComment = true;
					});
					if (prev.notNil && { prev == $/ } && { ch == $* }, {
						inMultiLineComment = true;
					});
				});
				inComment = inSingleLineComment || inMultiLineComment;
				if (inComment.not, {
					if (ch == $(, {
						bracketIndent = bracketIndent + 1;
					});
					if (ch == $), {
						bracketIndent = bracketIndent - 1;
						if (bracketIndent == 0, {
							index = index + 1;
							while ({ (index <= lastIndex) && { this.prIsWhitespace(text[index]) } }, {
								index = index + 1;
							});
							if ((index <= lastIndex) && { text[index] == $; }, {
								index = index + 1;
							});
							^index;
						});
					});
				});
				index = index + 1;
			});
		});
		^text.size;
	}

	*prEndsHeader {
		|text, index|
		^(index >= text.size or: { text[index] == $\n });
	}

	*prFormatFxNumber {
		|value|
		var frac, rounded, sign, text, whole;
		// Split the number before converting to an integer. Multiplying by 1e8 first
		// overflows Float.asInteger, which is a 32-bit cast, and a frequency then
		// prints as a double minus.
		rounded = value.round(1e-8);
		sign = "";
		if (rounded < 0, {
			sign = "-";
			rounded = rounded.neg;
		});
		whole = rounded.asInteger;
		frac = ((rounded - whole) * 100000000).round.asInteger;
		if (frac >= 100000000, {
			whole = whole + 1;
			frac = 0;
		});
		if (frac <= 0, {
			^(sign ++ whole.asString);
		});
		text = frac.asString.padLeft(8, "0");
		while ({
			(text.size > 1) and: { text.last == $0 }
		}, {
			text = text.copyRange(0, text.size - 2);
		});
		^(sign ++ whole.asString ++ "." ++ text);
	}

	*prFxChainCall {
		|synthId, inserts, enabled|
		var body, lines;
		if (inserts.size == 0, {
			body = "[]";
		}, {
			lines = inserts.collect({
				|insert|
				"\t" ++ this.prFxInsertText(insert)
			});
			body = "[\n" ++ lines.join(",\n") ++ "\n]";
		});
		if (enabled.isNil, {
			^(format("Seq().setFxChain(%, %);", this.prSymbolText(synthId), body));
		});
		^(format("Seq().setFxChain(%, %, enabled: %);", this.prSymbolText(synthId), body, enabled));
	}

	*prFxChainCallRange {
		|text, id|
		var matches, range;
		if (text.isNil or: { text.size == 0 }, { ^nil });
		matches = text.findRegexp(prSetFxChainRegexp);
		if (matches.isNil or: { matches.size == 0 }, { ^nil });
		range = nil;
		matches.do({
			|match|
			var end, idAt, open, read;
			open = match[0] + match[1].size;
			while ({
				(open < text.size) and: { this.prIsWhitespace(text[open]) }
			}, {
				open = open + 1;
			});
			if ((open < text.size) and: { text[open] == $( }, {
				idAt = open + 1;
				while ({
					(idAt < text.size) and: { this.prIsWhitespace(text[idAt]) }
				}, {
					idAt = idAt + 1;
				});
				read = this.prReadSymbol(text, idAt);
				if (read.notNil and: { read[0] == id }, {
					end = this.prEndOfCall(text, open);
					range = [match[0], end];
				});
			});
		});
		^range;
	}

	*prFxChainRangeIn {
		|text, id, bodyStart, closeIndex|
		var range, slice;
		if (closeIndex <= bodyStart, { ^nil });
		slice = text.copyRange(bodyStart, closeIndex - 1);
		range = this.prFxChainCallRange(slice, id);
		if (range.isNil, { ^nil });
		^[range[0] + bodyStart, range[1] + bodyStart];
	}

	*prFxInsertText {
		|insert|
		var parts;
		parts = insert.effectClass.controlProperties.collect({
			|prop|
			var name, value;
			name = prop[0];
			value = insert.values[name];
			if (value.isNil, {
				nil
			}, {
				name.asString ++ ": " ++ this.prFormatFxNumber(value)
			});
		});
		parts = parts.reject({ |part| part.isNil });
		if (insert.enabled, {
			^(format("FxInsert(%, (%))", insert.effectClass.name, parts.join(", ")));
		});
		^(format("FxInsert(%, (%), enabled: false)", insert.effectClass.name, parts.join(", ")));
	}

	*prIsIdentChar {
		|ch|
		^(ch.isAlphaNum or: { ch == $_ });
	}

	*prIsWhitespace {
		|ch|
		^((ch == $ ) || (ch == $\t) || (ch == $\n) || (ch == $\r));
	}

	*prLastPatternRangeIn {
		|text, id, bodyStart, closeIndex|
		var range, slice;
		if (closeIndex <= bodyStart, { ^nil });
		slice = text.copyRange(bodyStart, closeIndex - 1);
		range = this.prPatternCallRange(slice, id);
		if (range.isNil, { ^nil });
		^[range[0] + bodyStart, range[1] + bodyStart];
	}

	*prMatchingClose {
		|text, openIndex|
		var bracketIndent, ch, inMultiLineComment, inSingleLineComment, index, lastIndex, prev;
		index = openIndex;
		lastIndex = text.size - 1;
		bracketIndent = 0;
		inSingleLineComment = false;
		inMultiLineComment = false;
		while ({ index <= lastIndex }, {
			ch = text[index];
			prev = if (index > 0, { text[index - 1] }, { nil });
			if (inSingleLineComment and: { ch == $\n }, {
				inSingleLineComment = false;
			});
			if (inMultiLineComment and: { prev == $* } and: { ch == $/ }, {
				inMultiLineComment = false;
				index = index + 1;
			}, {
				if (inSingleLineComment.not and: { inMultiLineComment.not }, {
					if (prev.notNil and: { prev == $/ } and: { ch == $/ }, {
						inSingleLineComment = true;
					});
					if (prev.notNil and: { prev == $/ } and: { ch == $* }, {
						inMultiLineComment = true;
					});
				});
				if (inSingleLineComment.not and: { inMultiLineComment.not }, {
					if (ch == $(, {
						bracketIndent = bracketIndent + 1;
					});
					if (ch == $), {
						bracketIndent = bracketIndent - 1;
						if (bracketIndent == 0, {
							^index;
						});
					});
				});
				index = index + 1;
			});
		});
		^nil;
	}

	*prPatternCallRange {
		|text, id|
		var matches, range;
		matches = this.prCallMatches(text);
		if (matches.size == 0, { ^nil });
		range = nil;
		matches.do({
			|match|
			var end, idAt, open, read;
			open = match[0] + match[1].size;
			while ({
				(open < text.size) and: { this.prIsWhitespace(text[open]) }
			}, {
				open = open + 1;
			});
			if ((open < text.size) and: { text[open] == $( }, {
				idAt = open + 1;
				while ({
					(idAt < text.size) and: { this.prIsWhitespace(text[idAt]) }
				}, {
					idAt = idAt + 1;
				});
				read = this.prReadSymbol(text, idAt);
				if (read.notNil and: { read[0] == id }, {
					end = this.prEndOfCall(text, open);
					range = [match[0], end];
				});
			});
		});
		^range;
	}

	*prPatternId {
		|text|
		var idAt, match, matches, open, read;
		matches = this.prCallMatches(text);
		if (matches.size == 0, { ^nil });
		match = matches[0];
		open = match[0] + match[1].size;
		while ({
			(open < text.size) and: { this.prIsWhitespace(text[open]) }
		}, {
			open = open + 1;
		});
		if ((open >= text.size) or: { text[open] != $( }, { ^nil });
		idAt = open + 1;
		while ({
			(idAt < text.size) and: { this.prIsWhitespace(text[idAt]) }
		}, {
			idAt = idAt + 1;
		});
		read = this.prReadSymbol(text, idAt);
		if (read.isNil, { ^nil });
		^read[0];
	}

	*prPatternNotFoundWarning {
		|id|
		^format("The pattern with ID % was not found in the sequencer's document.", id);
	}

	*prPrandRanges {
		|text, start, end|
		var ch, close, index, next, open, ranges, read, wordEnd;
		ranges = [];
		index = start;
		while ({ index < end }, {
			ch = text[index];
			next = text[index + 1];
			case
			{ (ch == $/) and: { next == $/ } } {
				index = text.find("\n", false, index) ? end;
			}
			{ (ch == $/) and: { next == $* } } {
				index = (text.find("*/", false, index + 2) ? end) + 2;
			}
			{ ch == $" } {
				index = index + 1;
				while ({
					(index < end) and: { text[index] != $" }
				}, {
					if (text[index] == $\\, {
						index = index + 1;
					});
					index = index + 1;
				});
				index = index + 1;
			}
			{ ch == $$ } {
				index = index + 2;
			}
			{ (ch == $\\) or: { ch == $' } } {
				read = this.prReadSymbol(text, index);
				if (read.isNil, {
					index = index + 1;
				}, {
					index = read[1];
				});
			}
			{ this.prIsIdentChar(ch) } {
				wordEnd = index;
				while ({
					(wordEnd < end) and: { this.prIsIdentChar(text[wordEnd]) }
				}, {
					wordEnd = wordEnd + 1;
				});
				if (text.copyRange(index, wordEnd - 1) == "Prand", {
					open = wordEnd;
					while ({
						(open < end) and: { this.prIsWhitespace(text[open]) }
					}, {
						open = open + 1;
					});
					if ((open < end) and: { text[open] == $( }, {
						close = this.prMatchingClose(text, open);
						if (close.notNil, {
							ranges = ranges.add([index, close + 1]);
						});
					});
				});
				index = wordEnd;
			}
			{ true } {
				index = index + 1;
			};
		});
		^ranges;
	}

	*prQueueCall {
		|items|
		var lines;
		if (items.size == 0, {
			^"Seq().queue([]);";
		});
		lines = items.collect({
			|item|
			"\t(id: " ++ this.prSymbolText(item.id) ++ ", repeats: " ++ item.repeats.asInteger ++ ")"
		});
		^"Seq().queue([\n" ++ lines.join(",\n") ++ "\n]);";
	}

	*prQueueCallRangeIn {
		|text, bodyStart, closeIndex|
		var end, matches, range, slice, start;
		if (closeIndex <= bodyStart, { ^nil });
		slice = text.copyRange(bodyStart, closeIndex - 1);
		matches = slice.findRegexp(prQueueRegexp);
		if (matches.isNil or: { matches.size == 0 }, { ^nil });
		start = matches.last[0];
		end = this.prEndOfCall(slice, start + matches.last[1].size);
		range = [start + bodyStart, end + bodyStart];
		^range;
	}

	*prReadSymbol {
		|text, start|
		var body, ch, index;
		if (start >= text.size, { ^nil });
		ch = text[start];
		if (ch == $\\, {
			index = start + 1;
			if (index >= text.size, { ^nil });
			if (this.prIsIdentChar(text[index]), {
				while ({
					(index < text.size) and: { this.prIsIdentChar(text[index]) }
				}, {
					index = index + 1;
				});
			}, {
				index = index + 1;
			});
			body = text.copyRange(start + 1, index - 1);
			^[body.asSymbol, index];
		});
		if (ch == $', {
			index = start + 1;
			body = "";
			while ({
				(index < text.size) and: { text[index] != $' }
			}, {
				body = body ++ text[index];
				index = index + 1;
			});
			if (index >= text.size, { ^nil });
			^[body.asSymbol, index + 1];
		});
		^nil;
	}

	*prReplaceRange {
		|text, start, end, insert|
		var prefix, suffix;
		prefix = if (start <= 0, { "" }, { text.copyRange(0, start - 1) });
		suffix = if (end >= text.size, { "" }, { text.copyRange(end, text.size - 1) });
		^prefix ++ insert ++ suffix;
	}

	*prSectionBodyStart {
		|text, openIndex|
		var index;
		index = openIndex;
		while ({
			(index < text.size) and: { text[index] != $\n }
		}, {
			index = index + 1;
		});
		if (index < text.size, { ^index + 1 });
		^text.size;
	}

	*prSectionOpen {
		|text, name|
		var after, at, header, marker;
		if (text.isNil or: { text.size == 0 }, { ^nil });
		header = "( // " ++ name;
		after = header.size;
		if (text.beginsWith(header) and: { this.prEndsHeader(text, after) }, {
			^0;
		});
		marker = "\n" ++ header ++ "\n";
		at = text.find(marker);
		if (at.isNil, { ^nil });
		^at + 1;
	}

	*prSectionRange {
		|text, name|
		var close, open;
		open = this.prSectionOpen(text, name);
		if (open.isNil, { ^nil });
		close = this.prMatchingClose(text, open);
		if (close.isNil, {
			close = text.size;
		});
		^[open, close];
	}

	*prSymbolText {
		|value|
		var text;
		text = value.asString;
		if (text.includes($ ), {
			^"'" ++ text ++ "'";
		});
		^"\\" ++ text;
	}

	*prTempoCall {
		|tempo|
		^("Seq().tempo_(" ++ this.prFormatFxNumber(tempo.round(0.001)) ++ ");");
	}

	*prTempoCallRangeIn {
		|text, bodyStart, closeIndex|
		var end, matches, range, slice, start;
		if (closeIndex <= bodyStart, { ^nil });
		slice = text.copyRange(bodyStart, closeIndex - 1);
		matches = slice.findRegexp(prTempoRegexp);
		if (matches.isNil or: { matches.size == 0 }, { ^nil });
		start = matches.last[0];
		end = this.prEndOfCall(slice, start + matches.last[1].size);
		range = [start + bodyStart, end + bodyStart];
		^range;
	}

	*prTextAppendingInSection {
		|text, openIndex, closeIndex, string|
		var body, bodyStart, newBody;
		bodyStart = this.prSectionBodyStart(text, openIndex);
		if (closeIndex <= bodyStart, {
			body = "";
		}, {
			body = text.copyRange(bodyStart, closeIndex - 1);
		});
		body = this.prTrimTrailingWhitespace(body);
		if (body.size > 0, {
			newBody = body ++ "\n" ++ string;
		}, {
			newBody = string;
		});
		if (newBody.size > 0 and: { newBody.last != $\n }, {
			newBody = newBody ++ "\n";
		});
		if ((bodyStart > 0) and: { text[bodyStart - 1] != $\n }, {
			newBody = "\n" ++ newBody;
		});
		if (closeIndex >= text.size, {
			newBody = newBody ++ ")\n";
			^this.prReplaceRange(text, bodyStart, text.size, newBody);
		});
		^this.prReplaceRange(text, bodyStart, closeIndex, newBody);
	}

	*prTextInsertingSectionAfter {
		|text, closeIndex, sectionText|
		var index, insert;
		index = closeIndex + 1;
		while ({
			(index < text.size) and: { text[index] == $\n }
		}, {
			index = index + 1;
		});
		insert = "\n\n" ++ sectionText;
		if (index < text.size, {
			if (insert.last != $\n, {
				insert = insert ++ "\n";
			});
			insert = insert ++ "\n";
		});
		^this.prReplaceRange(text, closeIndex + 1, index, insert);
	}

	*prTextInsertingSectionBefore {
		|text, openIndex, sectionText|
		var prefix, start;
		start = openIndex;
		while ({
			(start > 0) and: { text[start - 1] == $\n }
		}, {
			start = start - 1;
		});
		if (start == 0, {
			prefix = "\n";
		}, {
			prefix = "\n\n";
		});
		^this.prReplaceRange(text, start, openIndex, prefix ++ sectionText ++ "\n");
	}

	*prTextWithChipOrigins {
		|text, origins|
		var call, range;
		if (text.isNil, { text = "" });
		call = this.prArrangeCall(origins);
		range = this.prArrangeCallRange(text);
		if (range.isNil, {
			if (text.size > 0 and: { text.last != $\n }, {
				text = text ++ "\n";
			});
			^text ++ this.prArrangeTrailer(call);
		});
		^this.prReplaceRange(text, range[0], range[1], call);
	}

	*prTextWithFxChain {
		|text, id, source|
		var bodyStart, closeIndex, range, section;
		if (text.isNil, { text = "" });
		section = this.prSectionRange(text, "fx");
		if (section.isNil, {
			text = this.prTextWithNewSection(text, "fx");
			section = this.prSectionRange(text, "fx");
		});
		bodyStart = this.prSectionBodyStart(text, section[0]);
		closeIndex = section[1];
		range = this.prFxChainRangeIn(text, id, bodyStart, closeIndex);
		if (range.notNil, {
			if ((source.size == 0 or: { source.last != $\n }) and: { range[1] < text.size } and: { text[range[1]] == $) }, {
				source = source ++ "\n";
			});
			^(this.prReplaceRange(text, range[0], range[1], source));
		});
		^(this.prTextAppendingInSection(text, section[0], closeIndex, source));
	}

	*prTextWithNewSection {
		|text, name|
		var empty, end, following, followingRange, offset, preceding, precedingRange;
		if (text.isNil, { text = "" });
		empty = "( // " ++ name ++ "\n)\n";
		offset = -1;
		preceding = this.prAdjacentSectionName(name, offset);
		while ({ preceding.notNil }, {
			precedingRange = this.prSectionRange(text, preceding);
			if (precedingRange.notNil and: { precedingRange[1] < text.size }, {
				^this.prTextInsertingSectionAfter(text, precedingRange[1], empty);
			});
			offset = offset - 1;
			preceding = this.prAdjacentSectionName(name, offset);
		});
		offset = 1;
		following = this.prAdjacentSectionName(name, offset);
		while ({ following.notNil }, {
			followingRange = this.prSectionRange(text, following);
			if (followingRange.notNil, {
				^this.prTextInsertingSectionBefore(text, followingRange[0], empty);
			});
			offset = offset + 1;
			following = this.prAdjacentSectionName(name, offset);
		});
		end = text.size - 1;
		while ({
			(end >= 0) and: { text[end] == $\n }
		}, {
			end = end - 1;
		});
		if (end < 0, { ^empty });
		^text.copyRange(0, end) ++ "\n\n" ++ empty;
	}

	*prTextWithPattern {
		|text, sectionName, string|
		var closeIndex, id, openIndex, range, replaceRange;
		if (text.isNil, { text = "" });
		range = this.prSectionRange(text, sectionName);
		if (range.isNil, {
			text = this.prTextWithNewSection(text, sectionName);
			range = this.prSectionRange(text, sectionName);
		});
		openIndex = range[0];
		closeIndex = range[1];
		id = this.prPatternId(string);
		if (id.notNil, {
			replaceRange = this.prLastPatternRangeIn(text, id, this.prSectionBodyStart(text, openIndex), closeIndex);
			if (replaceRange.notNil, {
				if ((string.size == 0 or: { string.last != $\n }) and: { replaceRange[1] < text.size } and: { text[replaceRange[1]] == $) }, {
					string = string ++ "\n";
				});
				^this.prReplaceRange(text, replaceRange[0], replaceRange[1], string);
			});
		});
		^this.prTextAppendingInSection(text, openIndex, closeIndex, string);
	}

	*prTextWithQueue {
		|text, items|
		var bodyStart, closeIndex, range, section, source;
		if (text.isNil, { text = "" });
		source = this.prQueueCall(items);
		section = this.prSectionRange(text, "queue");
		if (section.isNil, {
			text = this.prTextWithNewSection(text, "queue");
			section = this.prSectionRange(text, "queue");
		});
		bodyStart = this.prSectionBodyStart(text, section[0]);
		closeIndex = section[1];
		range = this.prQueueCallRangeIn(text, bodyStart, closeIndex);
		if (range.notNil, {
			if ((source.size == 0 or: { source.last != $\n }) and: { range[1] < text.size } and: { text[range[1]] == $) }, {
				source = source ++ "\n";
			});
			^(this.prReplaceRange(text, range[0], range[1], source));
		});
		^(this.prTextAppendingInSection(text, section[0], closeIndex, source));
	}

	*prTextWithTempo {
		|text, tempo|
		var bodyStart, closeIndex, range, section, source;
		if (text.isNil, { text = "" });
		source = this.prTempoCall(tempo);
		section = this.prSectionRange(text, "setup");
		if (section.isNil, {
			text = this.prTextWithNewSection(text, "setup");
			section = this.prSectionRange(text, "setup");
		});
		bodyStart = this.prSectionBodyStart(text, section[0]);
		closeIndex = section[1];
		range = this.prTempoCallRangeIn(text, bodyStart, closeIndex);
		if (range.notNil, {
			if ((source.size == 0 or: { source.last != $\n }) and: { range[1] < text.size } and: { text[range[1]] == $) }, {
				source = source ++ "\n";
			});
			^(this.prReplaceRange(text, range[0], range[1], source));
		});
		if (source.last != $\n, {
			source = source ++ "\n";
		});
		^(this.prReplaceRange(text, bodyStart, bodyStart, source));
	}

	*prTextWithoutFxChain {
		|text, id|
		var bodyStart, closeIndex, end, range, section;
		if (text.isNil, { text = "" });
		section = this.prSectionRange(text, "fx");
		if (section.isNil, { ^text });
		bodyStart = this.prSectionBodyStart(text, section[0]);
		closeIndex = section[1];
		range = this.prFxChainRangeIn(text, id, bodyStart, closeIndex);
		if (range.isNil, { ^text });
		end = range[1];
		if ((end < text.size) and: { text[end] == $\n }, {
			end = end + 1;
		});
		^(this.prReplaceRange(text, range[0], end, ""));
	}

	*prTrimTrailingWhitespace {
		|text|
		var end;
		if (text.size == 0, { ^text });
		end = text.size - 1;
		while ({
			(end >= 0) and: { this.prIsWhitespace(text[end]) }
		}, {
			end = end - 1;
		});
		if (end < 0, { ^"" });
		^text.copyRange(0, end);
	}

	removeFxChain {
		|synthId|
		var next, text;
		Validator.validateMethodParameterType(synthId, Symbol, "synthId", "SequencerDocument", "removeFxChain");
		text = prDocument.getText ? "";
		next = this.class.prTextWithoutFxChain(text, synthId);
		if (next != text, {
			prDocument.selectRange(0, text.size);
			prDocument.selectedString_(next);
		});
		^this;
	}

	selectChoice {
		|id, index, count|
		var range, text;
		Validator.validateMethodParameterType(id, Symbol, "id", "SequencerDocument", "selectChoice");
		Validator.validateMethodParameterType(index, Integer, "index", "SequencerDocument", "selectChoice");
		Validator.validateMethodParameterType(count, Integer, "count", "SequencerDocument", "selectChoice");
		text = prDocument.getText ? "";
		range = this.class.prChoiceRange(text, id, index, count);
		if (range.notNil, {
			prDocument.selectRange(range[0], range[1] - range[0]);
			^this;
		});
		if (this.class.prPatternCallRange(text, id).notNil, {
			warn(format("The Prands of the pattern with ID % do not match the document, so the whole pattern was selected.", id));
		});
		this.selectPattern(id);
	}

	selectPattern {
		|id|
		var range, text;
		Validator.validateMethodParameterType(id, Symbol, "id", "SequencerDocument", "selectPattern");
		text = prDocument.getText ? "";
		range = this.class.prPatternCallRange(text, id);
		if (range.isNil, {
			warn(this.class.prPatternNotFoundWarning(id));
		}, {
			prDocument.selectRange(range[0], range[1] - range[0]);
		});
		^this;
	}

	writeChipOrigins {
		|origins|
		var next, text;
		Validator.validateMethodParameterType(origins, Dictionary, "origins", "SequencerDocument", "writeChipOrigins");
		text = prDocument.getText ? "";
		next = this.class.prTextWithChipOrigins(text, origins);
		if (next != text, {
			prDocument.selectRange(0, text.size);
			prDocument.selectedString_(next);
		});
		^this;
	}

	writeFxChain {
		|synthId, inserts, enabled|
		var next, source, text;
		Validator.validateMethodParameterType(synthId, Symbol, "synthId", "SequencerDocument", "writeFxChain");
		Validator.validateMethodParameterType(inserts, Array, "inserts", "SequencerDocument", "writeFxChain");
		inserts.do({
			|insert|
			Validator.validateMethodParameterType(insert, FxInsert, "inserts", "SequencerDocument", "writeFxChain");
		});
		Validator.validateMethodParameterType(enabled, Boolean, "enabled", "SequencerDocument", "writeFxChain", allowNil: true);
		source = this.class.prFxChainCall(synthId, inserts, enabled);
		text = prDocument.getText ? "";
		next = this.class.prTextWithFxChain(text, synthId, source);
		if (next != text, {
			prDocument.selectRange(0, text.size);
			prDocument.selectedString_(next);
		});
		^this;
	}

	writeQueue {
		|items|
		var next, text;
		Validator.validateMethodParameterType(items, Array, "items", "SequencerDocument", "writeQueue");
		items.do({
			|item|
			Validator.validateMethodParameterType(item, Dictionary, "items", "SequencerDocument", "writeQueue");
			Validator.validateMethodParameterType(item.id, Symbol, "id", "SequencerDocument", "writeQueue");
			Validator.validateMethodParameterType(item.repeats, Integer, "repeats", "SequencerDocument", "writeQueue");
		});
		text = prDocument.getText ? "";
		next = this.class.prTextWithQueue(text, items);
		if (next != text, {
			prDocument.selectRange(0, text.size);
			prDocument.selectedString_(next);
		});
		^this;
	}

	writeTempo {
		|tempo|
		var next, text;
		Validator.validateMethodParameterType(tempo, SimpleNumber, "tempo", "SequencerDocument", "writeTempo");
		text = prDocument.getText ? "";
		next = this.class.prTextWithTempo(text, tempo);
		if (next != text, {
			prDocument.selectRange(0, text.size);
			prDocument.selectedString_(next);
		});
		^this;
	}
}
