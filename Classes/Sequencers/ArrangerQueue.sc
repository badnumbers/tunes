ArrangerQueue : SCViewHolder {
	var prList;
	var prPlayingIndex;
	var prRows;
	var prSelectedIndex;
	var prSequencer;

	applyQueue {
		this.prRebuild;
	}

	applyQueuePlaying {
		|index|
		prPlayingIndex = index;
		this.prPaintRows;
	}

	init {
		|parent, sequencer|
		var playButton, stopButton;
		prSequencer = sequencer;
		prRows = [];
		prSelectedIndex = nil;
		prPlayingIndex = nil;
		playButton = this.prButton("Play", 80);
		stopButton = this.prButton("Stop", 80);
		playButton.mouseUpAction_({
			this.prPlay;
		});
		stopButton.mouseUpAction_({
			prSequencer.stop;
		});
		prList = View().background_(GuiPalette.default.colour2);
		prList.layout_(VLayout().margins_(0).spacing_(8));
		this.view = View(parent).background_(GuiPalette.default.colour3).layout_(
			VLayout(
				HLayout(playButton, stopButton),
				[ScrollView().hasHorizontalScroller_(false).canvas_(prList), s: 1]
			).margins_(10).spacing_(10)
		);
		this.prRebuild;
		^this;
	}

	*new {
		|parent, sequencer|
		Validator.validateMethodParameterType(parent, View, "parent", "ArrangerQueue", "new");
		Validator.validateMethodParameterType(sequencer, Sequencer, "sequencer", "ArrangerQueue", "new");
		^super.new.init(parent, sequencer);
	}

	prButton {
		|text, width|
		var size;
		size = width@36;
		^EnhancedButton()
			.background_(GuiPalette.default.colour3)
			.borderRadius_(3)
			.borderWidth_(2)
			.minSize_(size)
			.maxSize_(size)
			.font_(Font(size: 14))
			.string_(text)
			.stringColor_(GuiPalette.default.colour5)
			.align_(\center)
			.mouseEnterBorderColour_(GuiPalette.default.extreme2)
			.mouseEnterStringColour_(GuiPalette.default.extreme2)
			.mouseDownBackgroundColour_(GuiPalette.default.colour2);
	}

	prChangeRepeats {
		|index, delta|
		var items, repeats;
		items = prSequencer.queueItems;
		if ((index < 0) or: { index >= items.size }, { ^this });
		repeats = (items[index].repeats + delta).max(1);
		if (repeats == items[index].repeats, { ^this });
		items[index] = (id: items[index].id, repeats: repeats);
		prSequencer.queue(items);
		this.prRebuild;
	}

	prContainsPanelPoint {
		|point|
		var bounds;
		bounds = this.view.bounds;
		^(point.x >= 0 and: { point.y >= 0 } and: { point.x < bounds.width } and: { point.y < bounds.height });
	}

	prMakeRow {
		|item, index|
		var countText, downParent, dragging, grab, idText, minus, plus, row, rowIndex;
		rowIndex = index;
		row = BorderView(nil, Rect(0, 0, 200, 36)).background_(GuiPalette.default.colour2).borderColour_(GuiPalette.default.colour4).borderWidth_(1).borderRadius_(4);
		idText = StaticText().string_(item.id.asString).font_(Font(size: 14)).stringColor_(GuiPalette.default.extreme2).align_(\left);
		countText = StaticText().string_(item.repeats.asString).font_(Font(size: 14)).stringColor_(GuiPalette.default.extreme2).align_(\center).minWidth_(24);
		minus = this.prButton("-", 28);
		plus = this.prButton("+", 28);
		minus.mouseUpAction_({
			this.prChangeRepeats(rowIndex, -1);
		});
		plus.mouseUpAction_({
			this.prChangeRepeats(rowIndex, 1);
		});
		idText.acceptsMouse_(false);
		countText.acceptsMouse_(false);
		row.layout_(HLayout(idText, minus, countText, plus).margins_(4).spacing_(4));
		row.mouseDownAction_({
			|view, x, y, modifiers, buttonNumber|
			if (buttonNumber == 0, {
				grab = x@y;
				downParent = view.bounds.origin + grab;
				dragging = false;
			});
			nil
		});
		row.mouseMoveAction_({
			|view, x, y|
			var parentPoint;
			if (grab.notNil, {
				parentPoint = view.bounds.origin + (x@y);
				if (dragging.not and: { parentPoint.dist(downParent) > 4 }, {
					dragging = true;
				});
			});
			nil
		});
		row.mouseUpAction_({
			|view, x, y|
			var panelPoint;
			if (dragging, {
				panelPoint = this.prPanelPoint(view, x, y);
				if (this.prContainsPanelPoint(panelPoint).not, {
					this.prRemove(rowIndex);
				});
			}, {
				if (grab.notNil, {
					prSelectedIndex = rowIndex;
					this.prPaintRows;
				});
			});
			grab = nil;
			dragging = false;
			nil
		});
		^row;
	}

	prPaintRows {
		prRows.do({
			|row, index|
			if (index == prPlayingIndex, {
				row.borderColour_(GuiPalette.default.extreme2);
			}, {
				if (index == prSelectedIndex, {
					row.borderColour_(GuiPalette.default.colour5);
				}, {
					row.borderColour_(GuiPalette.default.colour4);
				});
			});
		});
	}

	prPanelPoint {
		|view, x, y|
		var point, parent;
		point = (view.bounds.left + x) @ (view.bounds.top + y);
		parent = view.parent;
		while ({ parent.notNil and: { parent !== this.view } }, {
			point = (parent.bounds.left + point.x) @ (parent.bounds.top + point.y);
			parent = parent.parent;
		});
		^point;
	}

	prPlay {
		var fromIndex;
		fromIndex = prSelectedIndex ? 0;
		prSequencer.playQueue(fromIndex);
	}

	prRebuild {
		var items;
		prRows.do({
			|row|
			row.remove;
		});
		prRows = [];
		prList.layout_(VLayout().margins_(0).spacing_(8));
		items = prSequencer.queueItems;
		if (prSelectedIndex.notNil and: { prSelectedIndex >= items.size }, {
			prSelectedIndex = if (items.isEmpty, { nil }, { items.size - 1 });
		});
		items.do({
			|item, index|
			var row;
			row = this.prMakeRow(item, index);
			prRows = prRows.add(row);
			prList.layout.add(row);
		});
		prList.layout.add(nil, stretch: 1);
		this.prPaintRows;
	}

	prRemove {
		|index|
		var items;
		items = prSequencer.queueItems;
		if ((index < 0) or: { index >= items.size }, { ^this });
		items.removeAt(index);
		if (prSelectedIndex == index, {
			prSelectedIndex = nil;
		}, {
			if (prSelectedIndex.notNil and: { prSelectedIndex > index }, {
				prSelectedIndex = prSelectedIndex - 1;
			});
		});
		prSequencer.queue(items);
		this.prRebuild;
	}

	selectedIndex {
		^prSelectedIndex;
	}
}
