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
package fr.paris.lutece.plugins.quicklinks.business;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import java.io.ByteArrayInputStream;
import java.io.InputStream;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;

import fr.paris.lutece.portal.service.upload.MultipartItem;
import fr.paris.lutece.portal.web.upload.MultipartHttpServletRequest;
import fr.paris.lutece.test.LuteceTestCase;
import fr.paris.lutece.test.mocks.MockHttpServletRequest;

/**
 * Modification of a URL entry: an empty file field keeps the image, an empty description is saved.
 */
public class EntryUrlParametersTest extends LuteceTestCase
{
    private static final byte [ ] IMAGE = new byte [ ] {
            1, 2, 3
    };

    @Test
    public void testModifyingWithoutAFileKeepsTheImage( )
    {
        EntryUrl entry = storedEntry( );

        assertNull( entry.setSpecificParameters( request( "description", item( "", new byte [ 0 ], "application/octet-stream" ) ) ) );

        assertArrayEquals( IMAGE, entry.getImage( ), "an empty file field should keep the image" );
        assertEquals( "image/png", entry.getImageMimeType( ), "an empty file field should keep the image type" );
    }

    @Test
    public void testModifyingWithAFileReplacesTheImage( )
    {
        EntryUrl entry = storedEntry( );
        byte [ ] newImage = new byte [ ] {
                4, 5
        };

        assertNull( entry.setSpecificParameters( request( "description", item( "new.gif", newImage, "image/gif" ) ) ) );

        assertArrayEquals( newImage, entry.getImage( ) );
        assertEquals( "image/gif", entry.getImageMimeType( ) );
    }

    @Test
    public void testModifyingWithoutAFilePartKeepsTheImage( )
    {
        EntryUrl entry = storedEntry( );

        assertNull( entry.setSpecificParameters( request( "description", null ) ) );

        assertArrayEquals( IMAGE, entry.getImage( ), "a request without file part should keep the image" );
    }

    @Test
    public void testDescriptionCanBeCleared( )
    {
        EntryUrl entry = storedEntry( );

        assertNull( entry.setSpecificParameters( request( "", null ) ) );

        assertEquals( "", entry.getDescription( ), "an empty description should be saved" );
    }

    private EntryUrl storedEntry( )
    {
        EntryUrl entry = new EntryUrl( );
        entry.setDescription( "old description" );
        entry.setImage( IMAGE );
        entry.setImageMimeType( "image/png" );

        return entry;
    }

    private MultipartHttpServletRequest request( String strDescription, MultipartItem image )
    {
        Map<String, String [ ]> parameters = new HashMap<>( );
        parameters.put( "url", new String [ ] {
                "https://example.org"
        } );
        parameters.put( "description", new String [ ] {
                strDescription
        } );
        parameters.put( "target", new String [ ] {
                ""
        } );
        parameters.put( "update_image", new String [ ] {
                "true"
        } );
        parameters.put( "display_properties", new String [ ] {
                "2"
        } );
        parameters.put( "link_properties", new String [ ] {
                "2"
        } );
        Map<String, List<MultipartItem>> files = new HashMap<>( );
        if ( image != null )
        {
            files.put( "image", List.of( image ) );
        }

        return new MultipartHttpServletRequest( new MockHttpServletRequest( ), files, parameters );
    }

    private static MultipartItem item( String strName, byte [ ] content, String strContentType )
    {
        return new MultipartItem( )
        {
            @Override
            public String getFieldName( )
            {
                return "image";
            }

            @Override
            public String getName( )
            {
                return strName;
            }

            @Override
            public String getContentType( )
            {
                return strContentType;
            }

            @Override
            public long getSize( )
            {
                return content.length;
            }

            @Override
            public InputStream getInputStream( )
            {
                return new ByteArrayInputStream( content );
            }

            @Override
            public byte [ ] get( )
            {
                return content;
            }

            @Override
            public void delete( )
            {
                // nothing stored
            }
        };
    }
}
