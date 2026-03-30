from playwright.sync_api import sync_playwright

with sync_playwright() as p:
    browser = p.chromium.launch(headless=True)
    page = browser.new_page()

    # Navigate to template list page
    page.goto('http://localhost:3002/templates')
    page.wait_for_load_state('networkidle')

    # Take screenshot
    page.screenshot(path='/tmp/template_list.png', full_page=True)
    print("Screenshot saved to /tmp/template_list.png")

    # Check if table has data
    rows = page.locator('.ant-table-tbody tr').all()
    print(f"Found {len(rows)} table rows")

    # Get table content
    for i, row in enumerate(rows[:5]):  # Show first 5 rows
        text = row.text_content()
        print(f"Row {i+1}: {text[:100]}...")

    browser.close()
