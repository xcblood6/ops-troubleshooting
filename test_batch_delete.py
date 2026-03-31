from playwright.sync_api import sync_playwright
import time

with sync_playwright() as p:
    browser = p.chromium.launch(headless=True)
    page = browser.new_page()

    # Step 1: 讬初始 template count
    print("Step 1: Check initial template count...")
    page.goto('http://localhost:3002/templates')
    page.wait_for_load_state('networkidle')
    initial_rows = len(page.locator('.ant-table-tbody tr').all())
    print(f"Initial templates: {initial_rows}")

    # Step 2: Create new template
    print("\nStep 2: Creating new template...")
    page.click('button:has-text("新建流程")')
    page.wait_for_load_state('networkidle')
    page.wait_for_timeout(1000)

    # Fill form
    page.fill('input[placeholder="流程名称 *"]', f'测试流程-{int(time.time())}')
    page.fill('input[placeholder="流程描述（可选)"]', '自动化测试创建的流程')
    page.fill('input[placeholder="问题现象（可选)"]', '测试问题现象')


    # Add a task node
    page.wait_for_timeout(300)
    canvas = page.locator('canvas').first
    canvas.click(position={'x': 300, 'y': 200})
    page.wait_for_timeout(500)

    # Step 3: Save template
    print("\nStep 3: Saving template...")
    page.click('button:has-text("保存")')
    page.wait_for_timeout(2000)

    # Step 4: Verify in list
    current_url = page.url
    print(f"Current URL: {current_url}")

    # Navigate to list
    page.goto('http://localhost:3002/templates')
    page.wait_for_load_state('networkidle')

    final_rows = len(page.locator('.ant-table-tbody tr').all())
    print(f"Final templates: {final_rows}")

    if final_rows > initial_rows:
        print("SUCCESS: New template saved!")
    else:
        print("FAIL: Template count stayed same")

    # Screenshot for debugging
    page.screenshot(path='/tmp/debug_batch.png', full_page=True)

    print("Debug screenshot saved to /tmp/debug_batch.png")

    browser.close()
