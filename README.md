local Players = game:GetService("Players")
local RunService = game:GetService("RunService")
local UserInputService = game:GetService("UserInputService")

local lp = Players.LocalPlayer
local enabled = false
local buddhaSize = Vector3.new(80, 120, 80)

local ScreenGui = Instance.new("ScreenGui", game.CoreGui)
ScreenGui.ResetOnSpawn = false

local Frame = Instance.new("Frame", ScreenGui)
Frame.Size = UDim2.new(0, 200, 0, 100)
Frame.Position = UDim2.new(0.5, -100, 0.5, -50)
Frame.BackgroundColor3 = Color3.fromRGB(30, 30, 30)
Frame.Active = true
Instance.new("UICorner", Frame)

local Title = Instance.new("TextLabel", Frame)
Title.Text = "BUDDHA HITBOX"
Title.Size = UDim2.new(1, 0, 0, 30)
Title.BackgroundTransparency = 1
Title.TextColor3 = Color3.fromRGB(0, 255, 0)

local Toggle = Instance.new("TextButton", Frame)
Toggle.Size = UDim2.new(0.8, 0, 0, 40)
Toggle.Position = UDim2.new(0.1, 0, 0.45, 0)
Toggle.Text = "OFF"
Toggle.BackgroundColor3 = Color3.fromRGB(170, 0, 0)

local dragging = false
local dragInput, dragStart, startPos

Frame.InputBegan:Connect(function(input)
	if input.UserInputType == Enum.UserInputType.MouseButton1 or input.UserInputType == Enum.UserInputType.Touch then
		dragging = true
		dragStart = input.Position
		startPos = Frame.Position
		
		input.Changed:Connect(function()
			if input.UserInputState == Enum.UserInputState.End then
				dragging = false
			end
		end)
	end
end)

Frame.InputChanged:Connect(function(input)
	if input.UserInputType == Enum.UserInputType.MouseMovement or input.UserInputType == Enum.UserInputType.Touch then
		dragInput = input
	end
end)

UserInputService.InputChanged:Connect(function(input)
	if input == dragInput and dragging then
		local delta = input.Position - dragStart
		Frame.Position = UDim2.new(
			startPos.X.Scale,
			startPos.X.Offset + delta.X,
			startPos.Y.Scale,
			startPos.Y.Offset + delta.Y
		)
	end
end)

local function updateToggleUI()
	if enabled then
		Toggle.Text = "ON"
		Toggle.BackgroundColor3 = Color3.fromRGB(0, 170, 0)
	else
		Toggle.Text = "OFF"
		Toggle.BackgroundColor3 = Color3.fromRGB(170, 0, 0)
	end
end

Toggle.MouseButton1Click:Connect(function()
	enabled = not enabled
	updateToggleUI()
end)

UserInputService.InputBegan:Connect(function(input, gameProcessed)
	if gameProcessed then return end
	if input.KeyCode == Enum.KeyCode.E then
		enabled = not enabled
		updateToggleUI()
	end
end)

local function isBuddhaActive(char)
	local root = char:FindFirstChild("HumanoidRootPart")
	if not root then return false end
	return root.Size.Magnitude > 6
end

local lastChar = nil
local lastRoot = nil

RunService.RenderStepped:Connect(function()
	if not enabled then return end
	
	local char = lp.Character
	if not char then return end
	
	if not isBuddhaActive(char) then return end
	
	local root = char:FindFirstChild("HumanoidRootPart")
	if root and root ~= lastRoot then
		pcall(function()
			root.Size = buddhaSize
			lastRoot = root
		end)
	end
end)

print("Buddha Hitbox Loaded")
