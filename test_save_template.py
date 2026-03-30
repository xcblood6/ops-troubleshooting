from playwright.sync_api import sync_playwright
import time

with sync_playwright() as p:
    browser = p.chromium.launch(headless=True)
    page = browser.new_page()

    # Step 1: Go to template list and count existing templates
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

    # Take screenshot to see page structure
    page.screenshot(path='/tmp/editor_page.png', full_page=True)
    print("Editor screenshot saved to /tmp/editor_page.png")

    unique_name = f'测试流程-{int(time.time())}'

    # Fill form - use more specific selectors
    page.fill('input[placeholder="流程名称 *"]', unique_name)

    # Skip category selection for now - just save with minimal data

    # Add a task node via drag and drop
    print("Adding task node...")
    task_node = page.locator('.node-type-item:has-text("任务")')
    canvas = page.locator('.flow-canvas')
    task_node.drag_to(canvas, target_position={'x': 300, 'y': 200})
    page.wait_for_timeout(500)

    # Step 3: Save template
    print("\nStep 3: Saving template...")
    page.click('button:has-text("保存")')
    page.wait_for_timeout(3000)

    # Step 4: Check result
    print("\nStep 4: Verifying...")
    current_url = page.url
    print(f"Current URL: {current_url}")

    # Navigate to list
    page.goto('http://localhost:3002/templates')
    page.wait_for_load_state('networkidle')

    final_rows = len(page.locator('.ant-table-tbody tr').all())
    print(f"Final templates: {final_rows}")

    page.screenshot(path='/tmp/final_list.png', full_page=True)

    if final_rows > initial_rows:
        print(f"SUCCESS: Template count increased from {initial_rows} to {final_rows}")
    else:
        print(f"INFO: Template count is {final_rows}")

    browser.close()
