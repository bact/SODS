Feature: General bugs related to load files in SODS


  Scenario: Exception: Invalid number of columns created
    When load a spreadsheet from the resource "Top5Browsers"
    When load a spreadsheet from the resource "Timelog"
    When load a spreadsheet from the resource "Jay"
    # No crash so far? Then it's fine!

  Scenario: Excel does not provide an office:currency
    When load a spreadsheet from the resource "currency"
    # Not null pointer exception? Good!

  Scenario: The empty rows LibreOffice writes after the data are not loaded
    When load a spreadsheet from the resource "trailingFillerRows"
    When get the sheet "Data" from the spreadsheet
    Then the number of rows is 1
    When get the sheet "Empty" from the spreadsheet
    Then the number of rows is 1
