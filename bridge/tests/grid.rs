use std::sync::Arc;

use rowcraft::{CellKind, CellRange, CommandCall, Converted, PrintChoice, PrintFit, PrintPaper, PrintWhat, WorkbookSession};

fn typed(cells: &[(&str, &str)]) -> Arc<WorkbookSession> {
    let session = WorkbookSession::new();
    for (cell, input) in cells {
        run(&session, "cell.set", &format!(r#"{{"cell": "{cell}", "input": "{input}"}}"#));
    }
    session
}

fn run(session: &WorkbookSession, id: &str, params: &str) -> String {
    session.execute(id.into(), params.into()).unwrap()
}

#[test]
fn the_viewport_holds_the_cells_that_show_something() {
    let session = typed(&[("B2", "7"), ("C30", "outside")]);
    let view = session.viewport(0, 0, 9, 5, 0.0);
    assert_eq!((view.rows.len(), view.cols.len()), (10, 6));
    let texts: Vec<_> = view.cells.iter().map(|cell| (cell.row, cell.col, cell.text.as_str(), cell.numeric)).collect();
    assert_eq!(texts, [(1, 1, "7", true)]);
}

#[test]
fn a_hidden_row_is_left_out_and_later_rows_move_up() {
    let session = typed(&[("A1", "x")]);
    let height = session.row_top(1);
    run(&session, "home.hideRows", r#"{"rows": "2"}"#);
    let rows: Vec<_> = session.viewport(0, 0, 3, 0, 0.0).rows.iter().map(|row| row.index).collect();
    assert_eq!(rows, [0, 2, 3]);
    assert_eq!(session.row_top(2), height);
}

#[test]
fn a_merged_block_is_drawn_by_its_first_cell() {
    let session = typed(&[("A1", "title")]);
    run(&session, "home.mergeCells", r#"{"range": "A1:C1"}"#);
    let view = session.viewport(0, 0, 3, 3, 0.0);
    assert_eq!((view.merges[0].first_col, view.merges[0].last_col), (0, 2));
    assert_eq!(view.cells.iter().filter(|cell| !cell.text.is_empty()).count(), 1);
}

#[test]
fn a_point_finds_its_cell() {
    let session = WorkbookSession::new();
    let at = session.cell_at(session.col_left(3) + 1.0, session.row_top(5) + 1.0);
    assert_eq!((at.row, at.col), (5, 3));
}

#[test]
fn a_typed_value_goes_into_the_active_cell_and_the_selection_moves() {
    let session = WorkbookSession::new();
    session.select(2, 1, false).unwrap();
    let after = session.commit("5".into(), "down".into()).unwrap();
    assert_eq!((after.active_row, after.active_col), (3, 1));
    assert_eq!(session.cell_text(0, 2, 1).unwrap(), "5");
}

#[test]
fn bangla_text_survives_the_grid() {
    let session = typed(&[("A1", "বাংলা হিসাব")]);
    assert_eq!(session.viewport(0, 0, 0, 0, 0.0).cells[0].text, "বাংলা হিসাব");
}

#[test]
fn a_filter_lists_the_values_of_its_column() {
    let session = typed(&[("A1", "Name"), ("A2", "Rice"), ("A3", "Dal"), ("A4", "Rice")]);
    run(&session, "data.filter", r#"{"range": "A1:A4"}"#);
    let mut values: Vec<_> = session.filter_column(0, 0).into_iter().map(|value| value.text).collect();
    values.sort();
    assert_eq!(values, ["Dal", "Rice"]);
    run(&session, "data.filterBy", r#"{"column": "A", "values": ["Rice"]}"#);
    let rows: Vec<_> = session.viewport(0, 0, 3, 0, 0.0).rows.iter().map(|row| row.index).collect();
    assert_eq!(rows, [0, 1, 3]);
}

#[test]
fn a_table_header_lists_its_filter_values() {
    let session = typed(&[("A1", "Name"), ("A2", "Rice"), ("A3", "Dal")]);
    run(&session, "insert.table", r#"{"range": "A1:A3", "headers": true}"#);
    let revision = session.info().revision;
    assert_eq!(session.filter_column(0, 0).len(), 2);
    assert_eq!(session.info().revision, revision);
    assert!(!session.sheet_view().autofilter);
    run(&session, "data.filterBy", r#"{"column": "A", "values": ["Rice"]}"#);
    let shown: Vec<_> = session.filter_column(0, 0).into_iter().filter(|value| value.shown).collect();
    assert_eq!(shown.len(), 1);
    assert_eq!(shown[0].text, "Rice");
}

#[test]
fn a_chart_has_a_place_and_drawing_steps() {
    let session = typed(&[("A1", "a"), ("A2", "b"), ("B1", "1"), ("B2", "2")]);
    run(&session, "insert.chart", r#"{"range": "A1:B2", "type": "column", "title": "Sales"}"#);
    let objects = session.objects();
    assert_eq!(objects.len(), 1);
    assert!(!session.chart_prims(objects[0].index, 300.0, 200.0).is_empty());
    assert_eq!(session.chart_info(objects[0].id).unwrap().title, "Sales");
}

#[test]
fn a_drop_down_list_offers_its_items_and_refuses_others() {
    let session = WorkbookSession::new();
    run(&session, "data.validation", r#"{"range": "A1", "type": "list", "formula1": "Yes,No"}"#);
    assert_eq!(session.validation().unwrap().items, ["Yes", "No"]);
    assert_eq!(session.check_entry("Maybe".into()).unwrap().style, "stop");
    assert!(session.check_entry("Yes".into()).is_none());
}

fn call(id: &str, params: &str) -> CommandCall {
    CommandCall { id: id.into(), params: params.into() }
}

#[test]
fn commands_run_together_are_one_undo_step() {
    let session = WorkbookSession::new();
    let first = call("cell.set", r#"{"cell": "A1", "input": "1"}"#);
    session.execute_together(vec![first.clone(), call("cell.set", r#"{"cell": "B1", "input": "2"}"#)]).unwrap();
    assert_eq!(session.cell_text(0, 0, 1).unwrap(), "2");
    run(&session, "edit.undo", "{}");
    assert!(!session.info().can_undo);
    assert_eq!(session.cell_text(0, 0, 0).unwrap(), "");
    assert!(session.execute_together(vec![first, call("chart.set", "{}")]).is_err());
    assert_eq!(session.cell_text(0, 0, 0).unwrap(), "");
}

#[test]
fn printed_pages_repeat_the_heading_row_and_number_themselves() {
    let session = typed(&[("A1", "Name"), ("A200", "last")]);
    run(&session, "pageLayout.pageSetup", r#"{"titleRows": "1:1", "footer": "&RPage &P of &N, &F"}"#);
    let pages = session.print_pages("sales.xlsx".into(), as_set_up(PrintWhat::PrintArea));
    assert!(pages.len() > 1);
    let second = &pages[1];
    assert_eq!((second.blocks[0].cells.first_row, second.blocks[0].cells.last_row), (0, 0));
    assert_eq!(second.blocks[1].cells.first_row, pages[0].blocks[0].cells.last_row + 1);
    assert!((second.blocks[1].y - second.blocks[0].y - second.blocks[0].height).abs() < 0.01);
    assert_eq!(second.texts[0].text, format!("Page 2 of {}, sales.xlsx", pages.len()));
}

#[test]
fn a_frozen_session_keeps_what_the_workbook_held() {
    let session = typed(&[("A1", "before")]);
    let frozen = session.frozen();
    run(&session, "cell.set", r#"{"cell": "A1", "input": "after"}"#);
    assert_eq!(frozen.viewport(0, 0, 0, 0, 7.0).cells[0].text, "before");
    assert_eq!(session.viewport(0, 0, 0, 0, 7.0).cells[0].text, "after");
}

fn as_set_up(what: PrintWhat) -> PrintChoice {
    PrintChoice { what, fit: None, landscape: None, paper: None, gridlines: None, headings: None }
}

#[test]
fn a_print_choice_goes_before_the_page_setup_and_leaves_it_alone() {
    let session = typed(&[("A1", "a"), ("C300", "b")]);
    run(&session, "pageLayout.pageSetup", r#"{"printArea": "A1:B2"}"#);
    let last_row = |pages: &[rowcraft::PrintPage]| pages.last().unwrap().blocks.last().unwrap().cells.last_row;
    assert_eq!(last_row(&session.print_pages(String::new(), as_set_up(PrintWhat::Sheet))), 299);
    let cells = CellRange { first_row: 4, first_col: 0, last_row: 5, last_col: 1 };
    assert_eq!(session.print_pages(String::new(), as_set_up(PrintWhat::Cells { ranges: vec![cells] }))[0].blocks[0].cells, cells);
    let one = PrintChoice { fit: Some(PrintFit::OnePage), headings: Some(true), landscape: Some(true), ..as_set_up(PrintWhat::Sheet) };
    let pages = session.print_pages(String::new(), one);
    assert_eq!(pages.len(), 1);
    assert!(pages[0].width > pages[0].height && pages[0].heading_width > 0.0);
    assert_eq!(last_row(&session.print_pages(String::new(), as_set_up(PrintWhat::PrintArea))), 1);
}

#[test]
fn a_sheet_that_names_no_paper_gets_a4() {
    let session = typed(&[("A1", "a")]);
    let paper = || {
        let page = session.print_pages(String::new(), as_set_up(PrintWhat::Sheet)).remove(0);
        (page.width.floor(), page.height.floor())
    };
    assert_eq!(paper(), (595.0, 841.0));
    run(&session, "pageLayout.pageSetup", r#"{"paper": "Legal"}"#);
    assert_eq!(paper(), (612.0, 1008.0));
}

#[test]
fn pages_are_laid_out_for_the_paper_in_the_printer() {
    let session = typed(&[("A1", "a"), ("C300", "b")]);
    run(&session, "pageLayout.pageSetup", r#"{"paper": "Letter", "orientation": "landscape"}"#);
    let on = |width, height| {
        let choice = PrintChoice { paper: Some(PrintPaper { width, height }), ..as_set_up(PrintWhat::Sheet) };
        let page = session.print_pages(String::new(), choice).remove(0);
        (page.width.floor(), page.height.floor())
    };
    assert_eq!(on(595.0, 841.0), (595.0, 841.0));
    assert_eq!(on(841.0, 595.0), (841.0, 595.0));
}

#[test]
fn a_merged_block_shows_when_its_first_cell_is_out_of_view() {
    let session = typed(&[("A1", "Score out of 100")]);
    run(&session, "home.mergeCells", r#"{"range": "A1:E2"}"#);
    let cells = session.viewport(1, 3, 5, 8, 7.0).cells;
    assert_eq!((cells[0].row, cells[0].col, cells[0].text.as_str()), (0, 0, "Score out of 100"));
}

#[test]
fn the_whole_workbook_prints_sheet_after_sheet() {
    let session = typed(&[("A1", "first")]);
    run(&session, "home.insertSheet", "{}");
    run(&session, "cell.set", r#"{"cell": "A1", "input": "second"}"#);
    let pages = session.print_pages(String::new(), as_set_up(PrintWhat::Workbook));
    let texts: Vec<_> = pages.iter().map(|page| session.frozen_sheet(page.sheet).viewport(0, 0, 0, 0, 7.0).cells[0].text.clone()).collect();
    assert_eq!(texts.len(), 2);
    assert!(texts.contains(&"first".into()) && texts.contains(&"second".into()));
}

#[test]
fn text_becomes_dates_and_numbers_in_one_undo_step() {
    let session =
        typed(&[("A1", "'25/12/2026"), ("A2", "'৫-৪-২৬"), ("A3", "'31/02/2026"), ("A4", "'3 Dec 2026 14:30"), ("B1", "'৳১,৫০০"), ("B2", "=1+1")]);
    run(&session, "selection.set", r#"{"range": "A1:A4"}"#);
    assert_eq!(session.convert_cells(CellKind::DayFirst).unwrap(), Converted { cells: 3, left: 1 });
    let shown = |cell: u32| session.viewport(cell, 0, cell, 0, 7.0).cells[0].text.clone();
    assert_eq!([shown(0), shown(1), shown(2), shown(3)], ["25/12/2026", "05/04/2026", "31/02/2026", "03/12/2026 14:30"]);
    assert!(session.cell_format().col_width > 8.43, "the column widens for the dates");
    run(&session, "cell.set", r#"{"cell": "C1", "input": "=A1+1"}"#);
    run(&session, "edit.undo", "{}");
    run(&session, "edit.undo", "{}");
    run(&session, "selection.set", r#"{"range": "A1:B4"}"#);
    assert_eq!(session.convert_cells(CellKind::Number).unwrap(), Converted { cells: 1, left: 4 });
    assert_eq!(session.viewport(0, 1, 0, 1, 7.0).cells[0].text, "৳1,500");
    assert_eq!(session.convert_cells(CellKind::Text).unwrap().cells, 1);
    assert_eq!(session.convert_cells(CellKind::Number).unwrap().cells, 1);
}

#[test]
fn a_rule_changed_with_its_style_keeps_bold() {
    let session = typed(&[("A1", "5")]);
    let bold =
        r##"{"range": "A1:A3", "rule": {"type": "cellIs", "value": 1, "style": {"font": {"bold": true, "color": "#FF0000"}, "fill": "#00FF00"}}}"##;
    run(&session, "home.conditionalFormat", bold);
    let style = session.cond_formats()[0].style.clone();
    run(&session, "home.manageRules", &format!(r#"{{"edit": 0, "rule": {{"type": "cellIs", "value": 2, "style": {style}}}}}"#));
    let rule = &session.cond_formats()[0];
    assert_eq!((rule.rule.as_str(), &rule.style), ("Cell Value > 2", &style));
    assert!(style.contains(r#""bold":true"#));
}

#[test]
fn filter_colors_are_those_shown() {
    let session = typed(&[("A1", "Amount"), ("A2", "5"), ("A3", "50"), ("A4", "7")]);
    run(&session, "home.fillColor", r##"{"range": "A3", "color": "#FF0000"}"##);
    run(&session, "data.filter", r#"{"range": "A1:A4"}"#);
    assert_eq!(session.filter_colors(0, 0).fills, [None, Some(0xFFFF_0000_u32 as i32)]);
    run(&session, "data.filterBy", r##"{"column": "A", "fillColor": "#FF0000"}"##);
    assert_eq!(session.viewport(0, 0, 3, 0, 7.0).rows.iter().filter(|row| row.size > 0.0).count(), 2);
}

#[test]
fn a_selected_column_prints_as_far_as_it_is_used() {
    let session = typed(&[("A1", "a"), ("B40", "b")]);
    let column = |col| CellRange { first_row: 0, first_col: col, last_row: 1_048_575, last_col: col };
    let pages = |col| session.print_pages(String::new(), as_set_up(PrintWhat::Cells { ranges: vec![column(col)] }));
    assert_eq!(pages(1).last().unwrap().blocks[0].cells.last_row, 39);
    assert!(pages(9).is_empty());
}

#[test]
fn a_column_splits_at_the_app_s_separators() {
    for separator in [",", "\\t", " ", "|"] {
        let text = format!("one{separator}two");
        let session = typed(&[("A1", &text)]);
        run(&session, "data.textToColumns", &format!(r#"{{"delimiters": [], "other": "{separator}", "treatConsecutive": false}}"#));
        let cells = session.viewport(0, 0, 0, 1, 7.0).cells;
        assert_eq!(cells.iter().map(|cell| cell.text.as_str()).collect::<Vec<_>>(), ["one", "two"], "{separator}");
    }
}
