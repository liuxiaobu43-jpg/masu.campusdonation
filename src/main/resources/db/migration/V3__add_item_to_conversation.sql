-- Add item_id column to conversations table
ALTER TABLE conversations
ADD COLUMN item_id BIGINT NULL COMMENT '关联的物品ID';

-- Add foreign key constraint
ALTER TABLE conversations
ADD CONSTRAINT fk_conversation_item
FOREIGN KEY (item_id) REFERENCES items(id)
ON DELETE SET NULL;

-- Create index for better query performance
CREATE INDEX idx_conversation_item_id ON conversations(item_id);

