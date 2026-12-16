SequencerDocument {
	classvar prAddMidiSequenceRegexp = "Seq\\(\\)\\.addMidiSequence";
	classvar prArrangeRegexp = "Seq\\(\\)\\.arrange";
	classvar prComposeRegexp = "Seq\\(\\)\\.compose";
	classvar prSectionNames = #["setup", "note patterns", "composed patterns", "fx"];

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

	*prIsIdentChar {
		|ch|
		^(ch.isAlphaNum or: { ch == $_ });
	}

	*prIsWhitespace {
		|ch|
		^((ch == $ ) || (ch == $\t) || (ch == $\n) || (ch == $\r));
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

	*prPatternNotFoundWarning {
		|id|
		^format("The pattern with ID % was not found in the sequencer's document.", id);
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

	*prSymbolText {
		|value|
		var text;
		text = value.asString;
		if (text.includes($ ), {
			^"'" ++ text ++ "'";
		});
		^"\\" ++ text;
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

	*prAdjacentSectionName {
		|name, offset|
		var index;
		index = prSectionNames.indexOfEqual(name);
		if (index.isNil, { ^nil });
		index = index + offset;
		if ((index < 0) or: { index >= prSectionNames.size }, { ^nil });
		^prSectionNames[index];
	}

	*prEndsHeader {
		|text, index|
		^(index >= text.size or: { text[index] == $\n });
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
		var index;
		index = closeIndex + 1;
		while ({
			(index < text.size) and: { text[index] == $\n }
		}, {
			index = index + 1;
		});
		^this.prReplaceRange(text, closeIndex + 1, index, "\n\n" ++ sectionText);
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

	*prTextWithNewSection {
		|text, name|
		var empty, end, following, followingRange, preceding, precedingRange;
		if (text.isNil, { text = "" });
		empty = "( // " ++ name ++ "\n)\n";
		preceding = this.prAdjacentSectionName(name, -1);
		if (preceding.notNil, {
			precedingRange = this.prSectionRange(text, preceding);
			if (precedingRange.notNil and: { precedingRange[1] < text.size }, {
				^this.prTextInsertingSectionAfter(text, precedingRange[1], empty);
			});
		});
		following = this.prAdjacentSectionName(name, 1);
		if (following.notNil, {
			followingRange = this.prSectionRange(text, following);
			if (followingRange.notNil, {
				^this.prTextInsertingSectionBefore(text, followingRange[0], empty);
			});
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
}
