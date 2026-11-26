/*
 * Copyright (c) 2002-2026, City of Paris
 * All rights reserved.
 *
 * Redistribution and use in source and binary forms, with or without
 * modification, are permitted provided that the following conditions
 * are met:
 *
 *  1. Redistributions of source code must retain the above copyright notice
 *     and the following disclaimer.
 *
 *  2. Redistributions in binary form must reproduce the above copyright notice
 *     and the following disclaimer in the documentation and/or other materials
 *     provided with the distribution.
 *
 *  3. Neither the name of 'Mairie de Paris' nor 'Lutece' nor the names of its
 *     contributors may be used to endorse or promote products derived from
 *     this software without specific prior written permission.
 *
 * THIS SOFTWARE IS PROVIDED BY THE COPYRIGHT HOLDERS AND CONTRIBUTORS "AS IS"
 * AND ANY EXPRESS OR IMPLIED WARRANTIES, INCLUDING, BUT NOT LIMITED TO, THE
 * IMPLIED WARRANTIES OF MERCHANTABILITY AND FITNESS FOR A PARTICULAR PURPOSE
 * ARE DISCLAIMED. IN NO EVENT SHALL THE COPYRIGHT HOLDERS OR CONTRIBUTORS BE
 * LIABLE FOR ANY DIRECT, INDIRECT, INCIDENTAL, SPECIAL, EXEMPLARY, OR
 * CONSEQUENTIAL DAMAGES (INCLUDING, BUT NOT LIMITED TO, PROCUREMENT OF
 * SUBSTITUTE GOODS OR SERVICES; LOSS OF USE, DATA, OR PROFITS; OR BUSINESS
 * INTERRUPTION) HOWEVER CAUSED AND ON ANY THEORY OF LIABILITY, WHETHER IN
 * CONTRACT, STRICT LIABILITY, OR TORT (INCLUDING NEGLIGENCE OR OTHERWISE)
 * ARISING IN ANY WAY OUT OF THE USE OF THIS SOFTWARE, EVEN IF ADVISED OF THE
 * POSSIBILITY OF SUCH DAMAGE.
 *
 * License 1.0
 */
package fr.paris.lutece.plugins.quicklinks.web;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import org.junit.jupiter.api.Test;

/**
 * The internal link screens open the link services without a selected text: the link services then name the link after
 * the chosen page (pagelinkservice fills the link name with the selected text since LUT-35391)
 */
public class QuicklinksInternalLinkTemplateTest
{
    private static final String DIR = "webapp/WEB-INF/templates/admin/plugins/quicklinks/";
    private static final Pattern SELECTED_TEXT = Pattern.compile( "[?&]selected_text=([^&'\"]*)" );

    @Test
    public void testNoSelectedTextIsForced( ) throws IOException
    {
        for ( String strTemplate : new String [ ] {
                "create_entry_internal_link.html", "modify_entry_internal_link.html"
        } )
        {
            String strSource = Files.readString( Path.of( DIR + strTemplate ), StandardCharsets.UTF_8 );
            assertTrue( strSource.contains( "GetAvailableInsertServices.jsp" ), strTemplate + " should open the link services" );
            Matcher matcher = SELECTED_TEXT.matcher( strSource );
            while ( matcher.find( ) )
            {
                assertFalse( !matcher.group( 1 ).isEmpty( ), strTemplate + " should not force the selected text '" + matcher.group( 1 ) + "'" );
            }
        }
    }
}
