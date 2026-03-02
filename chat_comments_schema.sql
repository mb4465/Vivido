-- Chat Messages Table
CREATE TABLE IF NOT EXISTS public.chat_messages (
    id UUID PRIMARY KEY DEFAULT uuid_generate_v4(),
    room_id UUID NOT NULL REFERENCES public.rooms(id) ON DELETE CASCADE,
    user_id UUID NOT NULL REFERENCES auth.users(id) ON DELETE CASCADE,
    user_name TEXT NOT NULL,
    content TEXT NOT NULL,
    timestamp BIGINT NOT NULL,
    created_at TIMESTAMPTZ DEFAULT NOW()
);

-- Enable Realtime for Chat Messages
ALTER TABLE public.chat_messages REPLICA IDENTITY FULL;
ALTER PUBLICATION supabase_realtime ADD TABLE public.chat_messages;

-- RLS for Chat Messages
ALTER TABLE public.chat_messages ENABLE ROW LEVEL SECURITY;

CREATE POLICY "Users can view messages in joined rooms" ON public.chat_messages
    FOR SELECT USING (
        EXISTS (
            SELECT 1 FROM public.room_members
            WHERE room_id = chat_messages.room_id AND user_id = auth.uid()
        )
    );

CREATE POLICY "Users can send messages in joined rooms" ON public.chat_messages
    FOR INSERT WITH CHECK (
        EXISTS (
            SELECT 1 FROM public.room_members
            WHERE room_id = chat_messages.room_id AND user_id = auth.uid()
        )
    );

-- Canvas Comments Table
CREATE TABLE IF NOT EXISTS public.canvas_comments (
    id UUID PRIMARY KEY DEFAULT uuid_generate_v4(),
    room_id UUID NOT NULL REFERENCES public.rooms(id) ON DELETE CASCADE,
    user_id UUID NOT NULL REFERENCES auth.users(id) ON DELETE CASCADE,
    user_name TEXT NOT NULL,
    element_id TEXT NOT NULL,
    content TEXT NOT NULL,
    x REAL NOT NULL,
    y REAL NOT NULL,
    timestamp BIGINT NOT NULL,
    created_at TIMESTAMPTZ DEFAULT NOW()
);

-- Enable Realtime for Canvas Comments
ALTER TABLE public.canvas_comments REPLICA IDENTITY FULL;
ALTER PUBLICATION supabase_realtime ADD TABLE public.canvas_comments;

-- RLS for Canvas Comments
ALTER TABLE public.canvas_comments ENABLE ROW LEVEL SECURITY;

CREATE POLICY "Users can view comments in joined rooms" ON public.canvas_comments
    FOR SELECT USING (
        EXISTS (
            SELECT 1 FROM public.room_members
            WHERE room_id = canvas_comments.room_id AND user_id = auth.uid()
        )
    );

CREATE POLICY "Users can add comments in joined rooms" ON public.canvas_comments
    FOR INSERT WITH CHECK (
        EXISTS (
            SELECT 1 FROM public.room_members
            WHERE room_id = canvas_comments.room_id AND user_id = auth.uid()
        )
    );
