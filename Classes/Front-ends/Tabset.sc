Tabset : SCViewHolder {
	var prAddTabBody;
	var prAddTabLabel;
	var prAddTabPressed;
	var prAddTabStrip;
	var prAddTabView;
	var prAddViewFunc;
	var prBackgroundColour;
	var prCanSwitchTab;
	var prCloseFunc;
	var prCloseLabels;
	var prCornerRadius;
	var prForegroundColour;
	var prLabels;
	var prMinTabWidth;
	var prPageLayout;
	var prPagePadding;
	var prPageViews;
	var prPages;
	var prPagesView;
	var prSelectFunc;
	var prSelectedIndex;
	var prSelectedTabTextColour;
	var prStrips;
	var prTabBar;
	var prTabBarView;
	var prTabBodies;
	var prTabCount;
	var prTabFont;
	var prTabGapWidth;
	var prTabHeight;
	var prTabViews;
	var prUnselectedTabTextColour;
	var prRenameFields;
	var prRenameFunc;
	var prRenamingIndex;
	var prTabDirty;
	var prTabNames;

	addTab {
		|name, view|
		var body, closeLabel, header, index, label, renameField, selectTab, strip, tabStack, tabView;
		Validator.validateMethodParameterType(name, String, "name", "Tabset", "addTab");
		Validator.validateMethodParameterType(view, [View, SCViewHolder], "view", "Tabset", "addTab");
		index = prTabCount;
		label = StaticText().string_(name).align_(\center).stringColor_(prUnselectedTabTextColour).background_(Color.clear).font_(prTabFont);
		prLabels = prLabels.add(label);
		prTabNames = prTabNames.add(name);
		prTabDirty = prTabDirty.add(false);
		renameField = TextField().string_(name).align_(\center).font_(prTabFont).visible_(false);
		prRenameFields = prRenameFields.add(renameField);
		closeLabel = StaticText().string_("x").align_(\center).stringColor_(prUnselectedTabTextColour).background_(Color.clear).font_(prTabFont).minWidth_(16).maxWidth_(16);
		prCloseLabels = prCloseLabels.add(closeLabel);
		body = UserView().background_(Color.clear).canFocus_(false).drawFunc_({
			|view|
			this.prDrawTabBody(view);
		});
		prTabBodies = prTabBodies.add(body);
		strip = View().background_(prBackgroundColour).minHeight_(prTabGapWidth).maxHeight_(prTabGapWidth);
		prStrips = prStrips.add(strip);
		header = View().background_(Color.clear).layout_(
			HLayout(
				[StackLayout(label, renameField).mode_(\stackAll), s: 1],
				closeLabel
			).margins_(0).spacing_(0)
		);
		tabStack = StackLayout(
			View().background_(Color.clear).layout_(
				VLayout(
					[body, s: 1],
					strip
				).margins_(0).spacing_(0)
			),
			header
		).mode_(\stackAll);
		tabStack.index_(1);
		tabView = View().background_(Color.clear).layout_(tabStack);
		this.prApplyTabWidth(tabView, label, true);
		prTabViews = prTabViews.add(tabView);
		selectTab = {
			var tabIndex;
			tabIndex = prTabViews.indexOf(tabView);
			if (tabIndex.notNil, {
				this.prSelectTab(tabIndex);
			});
		};
		tabView.mouseUpAction_(selectTab);
		label.mouseUpAction_(selectTab);
		header.mouseUpAction_(selectTab);
		label.mouseDownAction_({
			|view, x, y, modifiers, buttonNumber, clickCount|
			var tabIndex;
			if (clickCount == 2, {
				tabIndex = prTabViews.indexOf(tabView);
				if (tabIndex.notNil, {
					this.prBeginRename(tabIndex);
				});
			});
			nil;
		});
		renameField.action_({
			var tabIndex;
			tabIndex = prTabViews.indexOf(tabView);
			if (tabIndex.notNil, {
				this.prCommitRename(tabIndex);
			});
		});
		renameField.keyDownAction_({
			|view, char, modifiers, unicode, keycode, key|
			var keyHandled, tabIndex;
			keyHandled = nil;
			if (key == ViewQtKey.escape, {
				tabIndex = prTabViews.indexOf(tabView);
				if (tabIndex.notNil, {
					this.prCancelRename(tabIndex);
				});
				keyHandled = true;
			});
			keyHandled;
		});
		renameField.focusLostAction_({
			var tabIndex;
			tabIndex = prTabViews.indexOf(tabView);
			if (tabIndex.notNil, {
				this.prCommitRename(tabIndex);
			});
		});
		closeLabel.mouseDownAction_({ true });
		closeLabel.mouseUpAction_({
			var tabIndex;
			tabIndex = prTabViews.indexOf(tabView);
			if (tabIndex.notNil, {
				this.prRequestCloseTab(tabIndex);
			});
			true;
		});
		prTabBar.insert(tabView, index);
		prPages.add(view);
		prPageViews = prPageViews.add(view);
		prTabCount = prTabCount + 1;
		if (index == 0, {
			this.prSelectTab(0);
		});
	}

	addViewFunc {
		^prAddViewFunc;
	}

	addViewFunc_ {
		|func|
		if (func.isNil, {
			prAddViewFunc = nil;
			this.prRemoveAddTab;
		}, {
			Validator.validateMethodParameterType(func, Function, "func", "Tabset", "addViewFunc_");
			prAddViewFunc = func;
			this.prShowAddTab;
		});
	}

	backgroundColour {
		^prBackgroundColour;
	}

	backgroundColour_ {
		|colour|
		Validator.validateMethodParameterType(colour, Color, "colour", "Tabset", "backgroundColour_");
		prBackgroundColour = colour;
		prTabBarView.background_(colour);
		this.prSyncStrips;
		this.prSyncAddTab;
	}

	canSwitchTab {
		^prCanSwitchTab;
	}

	canSwitchTab_ {
		|newCanSwitchTab|
		Validator.validateMethodParameterType(newCanSwitchTab, Boolean, "newCanSwitchTab", "Tabset", "canSwitchTab_");
		prCanSwitchTab = newCanSwitchTab;
	}

	closeFunc {
		^prCloseFunc;
	}

	closeFunc_ {
		|func|
		if (func.notNil, {
			Validator.validateMethodParameterType(func, Function, "func", "Tabset", "closeFunc_");
		});
		prCloseFunc = func;
	}

	cornerRadius {
		^prCornerRadius;
	}

	cornerRadius_ {
		|newCornerRadius|
		Validator.validateMethodParameterType(newCornerRadius, SimpleNumber, "newCornerRadius", "Tabset", "cornerRadius_");
		if (newCornerRadius < 0, {
			Error(format("The newCornerRadius parameter provided to Tabset.cornerRadius_ must not be less than 0. The value % was provided.", newCornerRadius)).throw;
		});
		prCornerRadius = newCornerRadius;
		prTabBodies.do({
			|body|
			body.refresh;
		});
		prPagesView.refresh;
		this.prSyncAddTab;
	}

	foregroundColour {
		^prForegroundColour;
	}

	foregroundColour_ {
		|colour|
		Validator.validateMethodParameterType(colour, Color, "colour", "Tabset", "foregroundColour_");
		prForegroundColour = colour;
		prTabBodies.do({
			|body|
			body.refresh;
		});
		prPagesView.refresh;
		this.prSyncStrips;
		this.prSyncAddTab;
	}

	init {
		var pages, tabBar;
		prTabCount = 0;
		prStrips = Array.new;
		prLabels = Array.new;
		prTabViews = Array.new;
		prTabBodies = Array.new;
		prSelectedIndex = nil;
		prBackgroundColour = Color.gray;
		prForegroundColour = Color.white;
		prTabHeight = 50;
		prTabGapWidth = 5;
		prTabFont = Font.default;
		prCornerRadius = 0;
		prSelectedTabTextColour = Color.black;
		prUnselectedTabTextColour = Color.grey;
		prPagePadding = 5;
		prAddViewFunc = nil;
		prAddTabView = nil;
		prAddTabLabel = nil;
		prAddTabStrip = nil;
		prAddTabBody = nil;
		prAddTabPressed = false;
		prMinTabWidth = 50;
		prCanSwitchTab = true;
		prSelectFunc = nil;
		prCloseLabels = Array.new;
		prPageViews = Array.new;
		prCloseFunc = nil;
		prRenameFields = Array.new;
		prRenameFunc = nil;
		prRenamingIndex = nil;
		prTabDirty = Array.new;
		prTabNames = Array.new;
		prTabBar = HLayout([nil, s: 1]).margins_(0).spacing_(prTabGapWidth);
		prPages = StackLayout().mode_(0);
		prTabBarView = View().background_(prBackgroundColour).layout_(prTabBar);
		this.prApplyTabHeight;
		tabBar = prTabBarView;
		prPagesView = UserView().background_(Color.clear).canFocus_(false).drawFunc_({
			|view|
			this.prDrawPages(view);
		});
		prPageLayout = VLayout(
			[View().background_(Color.clear).layout_(prPages), s: 1]
		).margins_(prPagePadding).spacing_(0);
		pages = View().background_(Color.clear).layout_(
			StackLayout(
				prPagesView,
				View().background_(Color.clear).layout_(prPageLayout)
			).mode_(\stackAll).index_(1)
		);
		this.view = View().background_(Color.clear).layout_(
			VLayout(tabBar, [pages, s: 1]).margins_(0).spacing_(0)
		);
	}

	minTabWidth {
		^prMinTabWidth;
	}

	minTabWidth_ {
		|newMinTabWidth|
		Validator.validateMethodParameterType(newMinTabWidth, SimpleNumber, "newMinTabWidth", "Tabset", "minTabWidth_");
		if (newMinTabWidth < 0, {
			Error(format("The newMinTabWidth parameter provided to Tabset.minTabWidth_ must not be less than 0. The value % was provided.", newMinTabWidth)).throw;
		});
		prMinTabWidth = newMinTabWidth;
		this.prApplyAllTabWidths;
		this.prSyncAddTab;
	}

	*new {
		^super.new.init;
	}

	pagePadding {
		^prPagePadding;
	}

	pagePadding_ {
		|newPagePadding|
		Validator.validateMethodParameterType(newPagePadding, SimpleNumber, "newPagePadding", "Tabset", "pagePadding_");
		if (newPagePadding < 0, {
			Error(format("The newPagePadding parameter provided to Tabset.pagePadding_ must not be less than 0. The value % was provided.", newPagePadding)).throw;
		});
		prPagePadding = newPagePadding;
		prPageLayout.margins_(prPagePadding);
	}

	prAddTabMouseDown {
		prAddTabPressed = true;
		prAddTabLabel.stringColor_(prSelectedTabTextColour);
	}

	prAddTabMouseLeave {
		if (prAddTabPressed, {
			prAddTabPressed = false;
			prAddTabLabel.stringColor_(prUnselectedTabTextColour);
		});
	}

	prAddTabMouseUp {
		if (prAddTabPressed, {
			prAddTabPressed = false;
			prAddTabLabel.stringColor_(prUnselectedTabTextColour);
			this.prRunAddViewFunc;
		});
	}

	prApplyAllTabWidths {
		prTabViews.do({
			|tabView, index|
			this.prApplyTabWidth(tabView, prLabels[index], true);
		});
	}

	prApplyTabHeight {
		var barHeight;
		barHeight = prTabHeight + prTabGapWidth;
		prTabBarView.minHeight_(barHeight);
		prTabBarView.maxHeight_(barHeight);
	}

	prApplyTabWidth {
		|tabView, label, includeClose = false|
		var width;
		width = label.string.bounds(prTabFont).width + 20;
		if (includeClose, {
			width = width + 16;
		});
		if (width < prMinTabWidth, {
			width = prMinTabWidth;
		});
		tabView.minWidth_(width);
		tabView.maxWidth_(width);
	}

	prDrawPages {
		|view|
		var height, radius, width;
		width = view.bounds.width;
		height = view.bounds.height;
		radius = prCornerRadius.min(width * 0.5).min(height);
		Pen.fillColor_(prForegroundColour);
		if (radius <= 0, {
			Pen.addRect(Rect(0, 0, width, height));
		}, {
			Pen.moveTo(0 @ 0);
			Pen.lineTo(width @ 0);
			Pen.lineTo(width @ (height - radius));
			Pen.arcTo(width @ height, (width - radius) @ height, radius);
			Pen.lineTo(radius @ height);
			Pen.arcTo(0 @ height, 0 @ (height - radius), radius);
		});
		Pen.fill;
	}

	prDrawTabBody {
		|view|
		var height, radius, width;
		width = view.bounds.width;
		height = view.bounds.height;
		radius = prCornerRadius.min(width * 0.5).min(height);
		Pen.fillColor_(prForegroundColour);
		if (radius <= 0, {
			Pen.addRect(Rect(0, 0, width, height));
		}, {
			Pen.moveTo(radius @ 0);
			Pen.arcTo(width @ 0, width @ radius, radius);
			Pen.lineTo(width @ height);
			Pen.lineTo(0 @ height);
			Pen.lineTo(0 @ radius);
			Pen.arcTo(0 @ 0, radius @ 0, radius);
		});
		Pen.fill;
	}

	prRemoveAddTab {
		if (prAddTabView.notNil, {
			prAddTabView.remove;
		});
		prAddTabView = nil;
		prAddTabLabel = nil;
		prAddTabStrip = nil;
		prAddTabBody = nil;
		prAddTabPressed = false;
	}

	prRemoveTab {
		|index|
		var page, selected, tabView;
		tabView = prTabViews[index];
		page = prPageViews[index];
		tabView.remove;
		page.asView.remove;
		prTabViews.removeAt(index);
		prLabels.removeAt(index);
		prCloseLabels.removeAt(index);
		prTabBodies.removeAt(index);
		prStrips.removeAt(index);
		prPageViews.removeAt(index);
		prRenameFields.removeAt(index);
		prTabNames.removeAt(index);
		prTabDirty.removeAt(index);
		if (prRenamingIndex == index, {
			prRenamingIndex = nil;
		}, {
			if (prRenamingIndex.notNil and: { prRenamingIndex > index }, {
				prRenamingIndex = prRenamingIndex - 1;
			});
		});
		prTabCount = prTabCount - 1;
		selected = prSelectedIndex;
		if (prTabCount == 0, {
			prSelectedIndex = nil;
		}, {
			if (index < selected, {
				prSelectedIndex = selected - 1;
				prPages.index_(prSelectedIndex);
				this.prSyncStrips;
				this.prSyncLabelColours;
			}, {
				if (index == selected, {
					prSelectedIndex = nil;
					this.prSelectTab(index.min(prTabCount - 1));
				});
			});
		});
	}

	prRequestCloseTab {
		|index|
		var allowed;
		if (index.isNil or: { index < 0 } or: { index >= prTabCount }, {
			^this;
		});
		allowed = true;
		if (prCloseFunc.notNil, {
			allowed = prCloseFunc.value(index);
			if (allowed.isNil, {
				allowed = true;
			});
		});
		if (allowed == false, {
			^this;
		});
		this.prRemoveTab(index);
	}

	prRunAddViewFunc {
		var index, name, pageView, result;
		if (prCanSwitchTab.not, {
			^this;
		});
		result = prAddViewFunc.value;
		name = nil;
		pageView = nil;
		if (result.isKindOf(Array) && { result.size == 2 }, {
			name = result[0];
			pageView = result[1];
		});
		if (name.isKindOf(String) && { pageView.isKindOf(View) || { pageView.isKindOf(SCViewHolder) } }, {
			index = prTabCount;
			this.addTab(name, pageView);
			this.prSelectTab(index);
		}, {
			"ERROR: The Function in Tabset.addViewFunc must return an Array of a String and a View or SCViewHolder.".postln;
		});
	}

	prSelectTab {
		|index|
		var switched;
		switched = index != prSelectedIndex;
		if (switched && { prCanSwitchTab.not }, {
			^this;
		});
		prSelectedIndex = index;
		prPages.index_(index);
		this.prSyncStrips;
		this.prSyncLabelColours;
		if (switched && { prSelectFunc.notNil }, {
			prSelectFunc.value(index);
		});
	}

	prShowAddTab {
		var onMouseDown, onMouseLeave, onMouseUp, tabStack;
		if (prAddTabView.notNil, {
			^this;
		});
		prAddTabLabel = StaticText().string_("+").align_(\center).stringColor_(prUnselectedTabTextColour).background_(Color.clear).font_(prTabFont);
		prAddTabBody = UserView().background_(Color.clear).canFocus_(false).drawFunc_({
			|view|
			this.prDrawTabBody(view);
		});
		prAddTabStrip = View().background_(prBackgroundColour).minHeight_(prTabGapWidth).maxHeight_(prTabGapWidth);
		tabStack = StackLayout(
			View().background_(Color.clear).layout_(
				VLayout(
					[prAddTabBody, s: 1],
					prAddTabStrip
				).margins_(0).spacing_(0)
			),
			prAddTabLabel
		).mode_(\stackAll);
		tabStack.index_(1);
		prAddTabView = View().background_(Color.clear).layout_(tabStack);
		this.prApplyTabWidth(prAddTabView, prAddTabLabel);
		onMouseDown = { this.prAddTabMouseDown };
		onMouseLeave = { this.prAddTabMouseLeave };
		onMouseUp = { this.prAddTabMouseUp };
		prAddTabView.mouseDownAction_(onMouseDown);
		prAddTabView.mouseLeaveAction_(onMouseLeave);
		prAddTabView.mouseUpAction_(onMouseUp);
		prAddTabLabel.mouseDownAction_(onMouseDown);
		prAddTabLabel.mouseLeaveAction_(onMouseLeave);
		prAddTabLabel.mouseUpAction_(onMouseUp);
		prTabBar.insert(prAddTabView, prTabCount);
	}

	prSyncAddTab {
		if (prAddTabLabel.notNil, {
			prAddTabLabel.font_(prTabFont);
			if (prAddTabPressed, {
				prAddTabLabel.stringColor_(prSelectedTabTextColour);
			}, {
				prAddTabLabel.stringColor_(prUnselectedTabTextColour);
			});
		});
		if (prAddTabStrip.notNil, {
			prAddTabStrip.background_(prBackgroundColour);
			prAddTabStrip.minHeight_(prTabGapWidth);
			prAddTabStrip.maxHeight_(prTabGapWidth);
		});
		if (prAddTabBody.notNil, {
			prAddTabBody.refresh;
		});
		if (prAddTabView.notNil && { prAddTabLabel.notNil }, {
			this.prApplyTabWidth(prAddTabView, prAddTabLabel);
		});
	}

	prSyncLabelColours {
		prLabels.do({
			|label, labelIndex|
			if (labelIndex == prSelectedIndex, {
				label.stringColor_(prSelectedTabTextColour);
			}, {
				label.stringColor_(prUnselectedTabTextColour);
			});
		});
		prCloseLabels.do({
			|closeLabel, labelIndex|
			if (labelIndex == prSelectedIndex, {
				closeLabel.stringColor_(prSelectedTabTextColour);
			}, {
				closeLabel.stringColor_(prUnselectedTabTextColour);
			});
		});
		this.prSyncAddTab;
	}

	prSyncStrips {
		prStrips.do({
			|strip, stripIndex|
			if (stripIndex == prSelectedIndex, {
				strip.background_(prForegroundColour);
			}, {
				strip.background_(prBackgroundColour);
			});
		});
	}

	selectFunc {
		^prSelectFunc;
	}

	selectFunc_ {
		|func|
		if (func.notNil, {
			Validator.validateMethodParameterType(func, Function, "func", "Tabset", "selectFunc_");
		});
		prSelectFunc = func;
	}

	selectedTabTextColour {
		^prSelectedTabTextColour;
	}

	selectedTabTextColour_ {
		|colour|
		Validator.validateMethodParameterType(colour, Color, "colour", "Tabset", "selectedTabTextColour_");
		prSelectedTabTextColour = colour;
		this.prSyncLabelColours;
	}

	tabFont {
		^prTabFont;
	}

	tabFont_ {
		|newTabFont|
		Validator.validateMethodParameterType(newTabFont, Font, "newTabFont", "Tabset", "tabFont_");
		prTabFont = newTabFont;
		prLabels.do({
			|label|
			label.font_(prTabFont);
		});
		prRenameFields.do({
			|renameField|
			renameField.font_(prTabFont);
		});
		prCloseLabels.do({
			|closeLabel|
			closeLabel.font_(prTabFont);
		});
		this.prApplyAllTabWidths;
		this.prSyncAddTab;
	}

	tabGapWidth {
		^prTabGapWidth;
	}

	tabGapWidth_ {
		|newTabGapWidth|
		Validator.validateMethodParameterType(newTabGapWidth, SimpleNumber, "newTabGapWidth", "Tabset", "tabGapWidth_");
		if (newTabGapWidth < 0, {
			Error(format("The newTabGapWidth parameter provided to Tabset.tabGapWidth_ must not be less than 0. The value % was provided.", newTabGapWidth)).throw;
		});
		prTabGapWidth = newTabGapWidth;
		prTabBar.spacing_(prTabGapWidth);
		prStrips.do({
			|strip|
			strip.minHeight_(prTabGapWidth);
			strip.maxHeight_(prTabGapWidth);
		});
		this.prApplyTabHeight;
		this.prSyncAddTab;
	}

	tabHeight {
		^prTabHeight;
	}

	tabHeight_ {
		|newTabHeight|
		Validator.validateMethodParameterType(newTabHeight, SimpleNumber, "newTabHeight", "Tabset", "tabHeight_");
		if (newTabHeight <= 0, {
			Error(format("The newTabHeight parameter provided to Tabset.tabHeight_ must be greater than 0. The value % was provided.", newTabHeight)).throw;
		});
		prTabHeight = newTabHeight;
		this.prApplyTabHeight;
	}

	unselectedTabTextColour {
		^prUnselectedTabTextColour;
	}

	unselectedTabTextColour_ {
		|colour|
		Validator.validateMethodParameterType(colour, Color, "colour", "Tabset", "unselectedTabTextColour_");
		prUnselectedTabTextColour = colour;
		this.prSyncLabelColours;
	}

	closeTab {
		|index|
		Validator.validateMethodParameterType(index, Integer, "index", "Tabset", "closeTab");
		if (index < 0 or: { index >= prTabCount }, {
			^this;
		});
		this.prRemoveTab(index);
	}

	renameFunc {
		^prRenameFunc;
	}

	renameFunc_ {
		|func|
		if (func.notNil, {
			Validator.validateMethodParameterType(func, Function, "func", "Tabset", "renameFunc_");
		});
		prRenameFunc = func;
	}

	tabName {
		|index|
		Validator.validateMethodParameterType(index, Integer, "index", "Tabset", "tabName");
		if (index < 0 or: { index >= prTabCount }, {
			^nil;
		});
		^prTabNames[index];
	}

	tabName_ {
		|index, name|
		Validator.validateMethodParameterType(index, Integer, "index", "Tabset", "tabName_");
		Validator.validateMethodParameterType(name, String, "name", "Tabset", "tabName_");
		if (index < 0 or: { index >= prTabCount }, {
			^this;
		});
		if (name.size == 0, {
			Error("The name parameter provided to Tabset.tabName_ must not be empty.").throw;
		});
		prTabNames[index] = name;
		this.prRefreshTabLabel(index);
	}

	tabDirty_ {
		|index, dirty|
		Validator.validateMethodParameterType(index, Integer, "index", "Tabset", "tabDirty_");
		Validator.validateMethodParameterType(dirty, Boolean, "dirty", "Tabset", "tabDirty_");
		if (index < 0 or: { index >= prTabCount }, {
			^this;
		});
		prTabDirty[index] = dirty;
		this.prRefreshTabLabel(index);
	}

	tabCount {
		^prTabCount;
	}

	prBeginRename {
		|index|
		var field;
		if (index.isNil or: { index < 0 } or: { index >= prTabCount }, {
			^this;
		});
		if (prRenamingIndex.notNil and: { prRenamingIndex != index }, {
			this.prCommitRename(prRenamingIndex);
		});
		prRenamingIndex = index;
		field = prRenameFields[index];
		field.string_(prTabNames[index]);
		prLabels[index].visible_(false);
		field.visible_(true);
		field.focus;
	}

	prCancelRename {
		|index|
		if (index.isNil or: { index < 0 } or: { index >= prTabCount }, {
			^this;
		});
		prRenameFields[index].visible_(false);
		prLabels[index].visible_(true);
		if (prRenamingIndex == index, {
			prRenamingIndex = nil;
		});
		this.prRefreshTabLabel(index);
	}

	prCommitRename {
		|index|
		var name;
		if (index.isNil or: { index < 0 } or: { index >= prTabCount }, {
			^this;
		});
		if (prRenamingIndex != index, {
			^this;
		});
		name = prRenameFields[index].string;
		if (name.isNil, {
			name = "";
		});
		name = name.stripWhiteSpace;
		prRenameFields[index].visible_(false);
		prLabels[index].visible_(true);
		prRenamingIndex = nil;
		if (name.size == 0, {
			this.prRefreshTabLabel(index);
			^this;
		});
		if (name != prTabNames[index], {
			prTabNames[index] = name;
			if (prRenameFunc.notNil, {
				prRenameFunc.value(index, name);
			});
		});
		this.prRefreshTabLabel(index);
	}

	prRefreshTabLabel {
		|index|
		var text;
		text = prTabNames[index];
		if (prTabDirty[index], {
			text = text ++ " *";
		});
		prLabels[index].string_(text);
		prRenameFields[index].string_(prTabNames[index]);
		this.prApplyTabWidth(prTabViews[index], prLabels[index], true);
	}
}
