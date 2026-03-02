CREATE TABLE IF NOT EXISTS public.canvas_elements (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    room_id TEXT NOT NULL REFERENCES public.rooms(id) ON DELETE CASCADE,
    user_id UUID NOT NULL REFERENCES auth.users(id),
    color INTEGER NOT NULL,
    stroke_width FLOAT NOT NULL,
    z_index INTEGER NOT NULL,
    points JSONB,
    x FLOAT,
    y FLOAT,
    width FLOAT,
    height FLOAT,
    center_x FLOAT,
    center_y FLOAT,
    radius FLOAT,
    text TEXT,
    font_size FLOAT,
    background_color INTEGER,
    created_at TIMESTAMP WITH TIME ZONE DEFAULT timezone('utc'::text, now()) NOT NULL
);

-- Enable RLS
ALTER TABLE public.canvas_elements ENABLE ROW LEVEL SECURITY;

-- Allow all users to read all elements
CREATE POLICY "Allow all read" ON public.canvas_elements FOR SELECT USING (true);

-- Allow authenticated users to insert elements
CREATE POLICY "Allow auth insert" ON public.canvas_elements FOR INSERT TO authenticated WITH CHECK (true);

-- Allow owners/users to update their own elements
CREATE POLICY "Allow user update" ON public.canvas_elements FOR UPDATE USING (auth.uid() = user_id);

-- Allow user to delete their own elements
CREATE POLICY "Allow user delete" ON public.canvas_elements FOR DELETE USING (auth.uid() = user_id);

-- Enable Realtime
ALTER PUBLICATION supabase_realtime ADD TABLE public.canvas_elements;
